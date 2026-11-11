package com.cinebot.auth.domain;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.SecretKey;

/**
 * Refresh-token values (ARCHITECTURE §7.1, §7.2). Login and registration issue a 256-bit random token.
 * Rotation derives the successor with HMAC-SHA256 so a retry inside the 10-second grace window can return that
 * same value. Only the SHA-256 hash is persisted.
 */
public final class RefreshTokenSecrets {

    public static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    public static final Duration REFRESH_TTL = Duration.ofDays(7);
    public static final Duration REUSE_GRACE = Duration.ofSeconds(10);
    public static final int RANDOM_BYTES = 32;

    private RefreshTokenSecrets() {
    }

    public static String random(SecureRandom random) {
        byte[] bytes = new byte[RANDOM_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String successor(SecretKey key, String parent) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            byte[] raw = mac.doFinal(parent.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Refresh token mac is unavailable");
        }
    }

    public static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("SHA-256 is unavailable");
        }
    }

    public static boolean sameHash(String left, String right) {
        byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
        byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(leftBytes, rightBytes);
    }

    /** Inclusive of the instant {@code successorCreatedAt + 10s}. */
    public static boolean withinGrace(Instant successorCreatedAt, Instant now) {
        return successorCreatedAt != null && !now.isAfter(successorCreatedAt.plus(REUSE_GRACE));
    }
}
