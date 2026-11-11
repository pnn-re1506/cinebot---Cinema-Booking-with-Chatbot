package com.cinebot.user.application;

import com.cinebot.common.domain.Role;
import java.time.Instant;

/** Profile returned to the account owner (contract {@code Me}). */
public record ProfileView(
        long id,
        String email,
        String fullName,
        String phone,
        String preferredLocale,
        Role role,
        boolean vip,
        Instant vipUntil) {
}
