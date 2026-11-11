package com.cinebot.user.api;

import com.cinebot.common.domain.Role;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/** Contract {@code Me}. */
public record MeResponse(
        long id,
        String email,
        String fullName,
        String phone,
        String preferredLocale,
        Role role,
        @JsonProperty("isVip") boolean isVip,
        Instant vipUntil) {
}
