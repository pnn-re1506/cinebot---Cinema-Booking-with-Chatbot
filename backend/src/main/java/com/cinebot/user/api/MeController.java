package com.cinebot.user.api;

import com.cinebot.common.error.ApiException;
import com.cinebot.common.error.ErrorCode;
import com.cinebot.user.application.ProfileUpdate;
import com.cinebot.user.application.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {

    private final UserAccountService accounts;

    public MeController(UserAccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/api/me")
    public MeResponse getMe(Authentication authentication) {
        return MeResponses.from(accounts.requireProfile(userId(authentication)));
    }

    @PutMapping(path = "/api/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    public MeResponse updateMe(@Valid @RequestBody UpdateMeRequest body, Authentication authentication) {
        return MeResponses.from(accounts.updateProfile(
                userId(authentication),
                new ProfileUpdate(body.fullName(), body.phone(), body.preferredLocale())));
    }

    private static long userId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED, null);
        }
        try {
            return Long.parseLong(authentication.getName());
        } catch (NumberFormatException ex) {
            throw new ApiException(ErrorCode.UNAUTHENTICATED, null);
        }
    }
}
