package com.cinebot.auth.api;

import com.cinebot.user.domain.PhoneNumbers;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @PasswordPolicy String password,
        @NotBlank @Size(min = 2, max = 100) String fullName,
        @NotBlank @Pattern(regexp = PhoneNumbers.PATTERN) String phone,
        @Pattern(regexp = "vi|en") String preferredLocale) {
}
