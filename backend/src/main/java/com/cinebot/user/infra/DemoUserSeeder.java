package com.cinebot.user.infra;

import com.cinebot.common.domain.Role;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.user.domain.EmailAddress;
import com.cinebot.user.domain.Locales;
import com.cinebot.user.domain.PasswordRules;
import com.cinebot.user.domain.PhoneNumbers;
import com.cinebot.user.domain.UserAccount;
import com.cinebot.user.domain.VipMembership;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent demo accounts from {@code classpath:seed/users.json}. VIP windows are computed from the injected clock
 * on each load so the VIP account is VIP at startup. Profiles {@code local} and {@code demo} run this at startup.
 */
@Component
public class DemoUserSeeder {

    private static final Logger log = LoggerFactory.getLogger(DemoUserSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final CinemaTime cinemaTime;
    private final ObjectMapper objectMapper;

    public DemoUserSeeder(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            Clock clock,
            CinemaTime cinemaTime,
            ObjectMapper objectMapper) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.cinemaTime = cinemaTime;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void seed() {
        ClassPathResource resource = new ClassPathResource("seed/users.json");
        if (!resource.exists()) {
            return;
        }
        SeedFile file = read(resource);
        if (file.password() == null || !PasswordRules.isAcceptable(file.password()) || file.users() == null
                || file.users().isEmpty()) {
            throw new IllegalStateException("seed/users.json is missing demo accounts");
        }
        String passwordHash = passwordEncoder.encode(file.password());
        Instant now = Instant.now(clock);
        for (SeedUser seedUser : file.users()) {
            upsert(seedUser, passwordHash, now);
        }
        log.info("Demo user seed applied to {} accounts", file.users().size());
    }

    private void upsert(SeedUser seedUser, String passwordHash, Instant now) {
        String email = EmailAddress.normalize(seedUser.email());
        String locale = Locales.orDefault(seedUser.preferredLocale());
        if (!EmailAddress.looksValid(email)
                || !PhoneNumbers.isValid(seedUser.phone())
                || seedUser.fullName() == null
                || seedUser.fullName().isBlank()
                || !Locales.isSupported(locale)) {
            throw new IllegalStateException("seed/users.json has an invalid account");
        }
        Role role = role(seedUser.role());
        Instant vipSince = null;
        Instant vipUntil = null;
        if (seedUser.vip()) {
            vipSince = now;
            vipUntil = VipMembership.plusTwelveMonths(now, cinemaTime.zone());
        }
        UserAccount existing = users.findByEmail(email).orElse(null);
        if (existing != null) {
            if (!existing.isSeed()) {
                return;
            }
            existing.applySeed(passwordHash, seedUser.fullName(), seedUser.phone(), role, locale, vipSince, vipUntil);
            return;
        }
        users.save(new UserAccount(
                email,
                passwordHash,
                seedUser.fullName(),
                seedUser.phone(),
                role,
                locale,
                vipSince,
                vipUntil,
                true,
                now));
    }

    private static Role role(String value) {
        try {
            return Role.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new IllegalStateException("seed/users.json has an invalid account");
        }
    }

    private SeedFile read(ClassPathResource resource) {
        try (InputStream in = resource.getInputStream()) {
            return objectMapper.readValue(in, SeedFile.class);
        } catch (IOException ex) {
            throw new IllegalStateException("seed/users.json could not be read");
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SeedFile(String password, List<SeedUser> users) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SeedUser(
            String email,
            String fullName,
            String phone,
            String role,
            String preferredLocale,
            boolean vip) {
    }
}
