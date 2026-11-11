package com.cinebot.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.security.SecureRandom;
import java.time.Instant;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class RefreshTokenSecretsTest {

    private final SecretKey key = new SecretKeySpec("0123456789abcdef0123456789abcdef".getBytes(), "HmacSHA256");

    @Test
    void loginTokenIs256BitsAndOnlyItsHashWouldBeStored() {
        String raw = RefreshTokenSecrets.random(new SecureRandom());
        assertThat(raw).hasSize(43);
        assertThat(RefreshTokenSecrets.hash(raw)).hasSize(64).isNotEqualTo(raw);
    }

    @Test
    void successorIsStableAndDistinctFromTheParent() {
        String parent = RefreshTokenSecrets.random(new SecureRandom());
        String first = RefreshTokenSecrets.successor(key, parent);
        String second = RefreshTokenSecrets.successor(key, parent);
        assertThat(first).isEqualTo(second).isNotEqualTo(parent);
        assertThat(RefreshTokenSecrets.sameHash(RefreshTokenSecrets.hash(first), RefreshTokenSecrets.hash(first))).isTrue();
    }

    @Test
    void graceIncludesTheTenthSecond() {
        Instant created = Instant.parse("2026-01-01T00:00:00Z");
        assertThat(RefreshTokenSecrets.withinGrace(created, created)).isTrue();
        assertThat(RefreshTokenSecrets.withinGrace(created, created.plusSeconds(10))).isTrue();
        assertThat(RefreshTokenSecrets.withinGrace(created, created.plusSeconds(11))).isFalse();
        assertThat(RefreshTokenSecrets.withinGrace(null, created)).isFalse();
    }
}
