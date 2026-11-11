package com.cinebot.user.api;

import com.cinebot.user.domain.PhoneNumbers;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateMeRequest(
        @NotBlank @Size(min = 2, max = 100) String fullName,
        @NotBlank @Pattern(regexp = PhoneNumbers.PATTERN) String phone,
        @NotNull @Pattern(regexp = "vi|en") String preferredLocale) {
}
