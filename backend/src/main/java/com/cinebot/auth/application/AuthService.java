package com.cinebot.auth.application;

import com.cinebot.auth.domain.RefreshToken;
import com.cinebot.auth.domain.RefreshTokenSecrets;
import com.cinebot.auth.infra.RefreshTokenRepository;
import com.cinebot.common.error.ApiException;
import com.cinebot.common.error.ErrorCode;
import com.cinebot.common.ratelimit.RateLimitPolicy;
import com.cinebot.common.ratelimit.RateLimiter;
import com.cinebot.user.application.NewCustomer;
import com.cinebot.user.application.ProfileView;
import com.cinebot.user.application.UserAccountService;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final int MAX_PRESENTED_TOKEN_LENGTH = 512;
    private static final int MAX_IP_LENGTH = 64;
    private static final int MAX_USER_AGENT_LENGTH = 512;

    private final UserAccountService accounts;
    private final RefreshTokenRepository tokens;
    private final RateLimiter rateLimiter;
    private final JwtEncoder jwtEncoder;
    private final SecretKey jwtSecretKey;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserAccountService accounts,
            RefreshTokenRepository tokens,
            RateLimiter rateLimiter,
            JwtEncoder jwtEncoder,
            SecretKey jwtSecretKey,
            Clock clock) {
        this.accounts = accounts;
        this.tokens = tokens;
        this.rateLimiter = rateLimiter;
        this.jwtEncoder = jwtEncoder;
        this.jwtSecretKey = jwtSecretKey;
        this.clock = clock;
    }

    @Transactional
    public IssuedSession register(NewCustomer customer, String remoteAddr, String userAgent) {
        rateLimiter.consume(RateLimitPolicy.REGISTER, rateKey(remoteAddr));
        ProfileView user = accounts.registerCustomer(customer);
        return issueFamily(user, remoteAddr, userAgent);
    }

    @Transactional
    public IssuedSession login(String email, String password, String remoteAddr, String userAgent) {
        rateLimiter.consume(RateLimitPolicy.LOGIN, rateKey(remoteAddr));
        ProfileView user = accounts.verifyCredentials(email, password)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS, null));
        return issueFamily(user, remoteAddr, userAgent);
    }

    /**
     * Rotation commits the new token. Reuse outside the grace window commits the family revocation and then fails
     * with {@code TOKEN_REUSED} (OpenAPI {@code refresh}).
     */
    @Transactional(noRollbackFor = ApiException.class)
    public IssuedSession refresh(String rawToken, String remoteAddr, String userAgent) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > MAX_PRESENTED_TOKEN_LENGTH) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED, null);
        }
        Instant now = Instant.now(clock);
        RefreshToken current = tokens.findByTokenHashForUpdate(RefreshTokenSecrets.hash(rawToken))
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, null));
        if (current.getReplacedById() != null) {
            return reused(current, rawToken, now);
        }
        if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(now)) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED, null);
        }
        ProfileView profile = accounts.requireProfile(current.getUserId());
        String nextRaw = RefreshTokenSecrets.successor(jwtSecretKey, rawToken);
        RefreshToken successor = new RefreshToken(
                current.getUserId(),
                RefreshTokenSecrets.hash(nextRaw),
                current.getFamilyId(),
                now.plus(RefreshTokenSecrets.REFRESH_TTL),
                now,
                clip(remoteAddr, MAX_IP_LENGTH),
                clip(userAgent, MAX_USER_AGENT_LENGTH));
        tokens.saveAndFlush(successor);
        current.replaceWith(successor.getId());
        return session(profile, nextRaw);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > MAX_PRESENTED_TOKEN_LENGTH) {
            return;
        }
        tokens.findByTokenHashForUpdate(RefreshTokenSecrets.hash(rawToken))
                .ifPresent(token -> revokeFamily(token.getFamilyId(), Instant.now(clock)));
    }

    private IssuedSession reused(RefreshToken current, String rawToken, Instant now) {
        String successorRaw = RefreshTokenSecrets.successor(jwtSecretKey, rawToken);
        RefreshToken successor = tokens.findById(current.getReplacedById()).orElse(null);
        if (successor != null
                && successor.getRevokedAt() == null
                && successor.getReplacedById() == null
                && successor.getExpiresAt().isAfter(now)
                && RefreshTokenSecrets.withinGrace(successor.getCreatedAt(), now)
                && RefreshTokenSecrets.sameHash(RefreshTokenSecrets.hash(successorRaw), successor.getTokenHash())) {
            ProfileView profile = accounts.requireProfile(successor.getUserId());
            return session(profile, successorRaw);
        }
        revokeFamily(current.getFamilyId(), now);
        throw new ApiException(ErrorCode.TOKEN_REUSED, null);
    }

    private void revokeFamily(UUID familyId, Instant now) {
        for (RefreshToken token : tokens.findByFamilyId(familyId)) {
            token.revoke(now);
        }
    }

    private IssuedSession issueFamily(ProfileView user, String remoteAddr, String userAgent) {
        Instant now = Instant.now(clock);
        String raw = RefreshTokenSecrets.random(secureRandom);
        tokens.save(new RefreshToken(
                user.id(),
                RefreshTokenSecrets.hash(raw),
                UUID.randomUUID(),
                now.plus(RefreshTokenSecrets.REFRESH_TTL),
                now,
                clip(remoteAddr, MAX_IP_LENGTH),
                clip(userAgent, MAX_USER_AGENT_LENGTH)));
        return session(user, raw);
    }

    private IssuedSession session(ProfileView user, String rawRefresh) {
        return new IssuedSession(accessToken(user), RefreshTokenSecrets.ACCESS_TTL.toSeconds(), user, rawRefresh);
    }

    private String accessToken(ProfileView user) {
        Instant now = Instant.now(clock);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(Long.toString(user.id()))
                .claim("role", user.role().name())
                .issuedAt(now)
                .expiresAt(now.plus(RefreshTokenSecrets.ACCESS_TTL))
                .id(UUID.randomUUID().toString())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static String rateKey(String remoteAddr) {
        if (remoteAddr == null || remoteAddr.isBlank()) {
            return "unknown";
        }
        return remoteAddr;
    }

    private static String clip(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }
}
