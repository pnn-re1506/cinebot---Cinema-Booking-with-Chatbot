package com.cinebot.user.application;

import com.cinebot.common.domain.Role;
import com.cinebot.common.error.ApiException;
import com.cinebot.common.error.ErrorCode;
import com.cinebot.user.domain.EmailAddress;
import com.cinebot.user.domain.Locales;
import com.cinebot.user.domain.PasswordRules;
import com.cinebot.user.domain.PhoneNumbers;
import com.cinebot.user.domain.UserAccount;
import com.cinebot.user.domain.VipMembership;
import com.cinebot.user.infra.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService implements UserQueryService, UserAccountService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String dummyHash;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        byte[] seed = new byte[24];
        new SecureRandom().nextBytes(seed);
        this.dummyHash = passwordEncoder.encode(Base64.getEncoder().encodeToString(seed));
    }

    @Override
    public Optional<UserContact> findContact(long userId) {
        return users.findById(userId).map(user -> new UserContact(
                user.getFullName(),
                user.getPhone(),
                user.getEmail(),
                Locale.forLanguageTag(user.getPreferredLocale())));
    }

    @Override
    @Transactional
    public ProfileView registerCustomer(NewCustomer customer) {
        requireRegistration(customer);
        String email = EmailAddress.normalize(customer.email());
        if (users.existsByEmail(email)) {
            throw new ApiException(ErrorCode.EMAIL_TAKEN, null);
        }
        Instant now = Instant.now(clock);
        UserAccount user = new UserAccount(
                email,
                passwordEncoder.encode(customer.password()),
                customer.fullName(),
                customer.phone(),
                Role.CUSTOMER,
                Locales.orDefault(customer.preferredLocale()),
                null,
                null,
                false,
                now);
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(ErrorCode.EMAIL_TAKEN, null);
        }
        return toView(user);
    }

    @Override
    public Optional<ProfileView> verifyCredentials(String email, String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty() || rawPassword.length() > PasswordRules.MAX_LENGTH) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, null);
        }
        String normalized = EmailAddress.normalize(email);
        Optional<UserAccount> found = users.findByEmail(normalized);
        String hash = found.map(UserAccount::getPasswordHash).orElse(dummyHash);
        boolean matches = matchesPassword(rawPassword, hash);
        if (found.isEmpty() || !matches) {
            return Optional.empty();
        }
        return Optional.of(toView(found.get()));
    }

    @Override
    public ProfileView requireProfile(long userId) {
        return users.findById(userId)
                .map(this::toView)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, null));
    }

    @Override
    @Transactional
    public ProfileView updateProfile(long userId, ProfileUpdate update) {
        requireProfileUpdate(update);
        UserAccount user = users.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, null));
        user.updateProfile(update.fullName(), update.phone(), update.preferredLocale());
        return toView(user);
    }

    private boolean matchesPassword(String rawPassword, String hash) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > PasswordRules.MAX_LENGTH) {
            passwordEncoder.matches("placeholder-1", dummyHash);
            return false;
        }
        return passwordEncoder.matches(rawPassword, hash);
    }

    private ProfileView toView(UserAccount user) {
        Instant now = Instant.now(clock);
        return new ProfileView(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getPreferredLocale(),
                user.getRole(),
                VipMembership.isVip(user.getVipSince(), user.getVipUntil(), now),
                user.getVipUntil());
    }

    private static void requireRegistration(NewCustomer customer) {
        String email = EmailAddress.normalize(customer.email());
        if (!EmailAddress.looksValid(email)
                || !PasswordRules.isAcceptable(customer.password())
                || !validName(customer.fullName())
                || !PhoneNumbers.isValid(customer.phone())
                || (customer.preferredLocale() != null
                        && !customer.preferredLocale().isBlank()
                        && !Locales.isSupported(customer.preferredLocale()))) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, null);
        }
    }

    private static void requireProfileUpdate(ProfileUpdate update) {
        if (!validName(update.fullName())
                || !PhoneNumbers.isValid(update.phone())
                || !Locales.isSupported(update.preferredLocale())) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, null);
        }
    }

    private static boolean validName(String fullName) {
        return fullName != null && !fullName.isBlank() && fullName.length() >= 2 && fullName.length() <= 100;
    }
}
