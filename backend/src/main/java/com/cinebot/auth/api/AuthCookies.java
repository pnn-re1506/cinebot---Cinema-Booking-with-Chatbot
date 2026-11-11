package com.cinebot.auth.api;

import com.cinebot.common.security.RefreshCookieSettings;
import java.time.Duration;
import org.springframework.http.ResponseCookie;

/** Cookie writer for {@code cb_refresh}. Attributes come from {@link RefreshCookieSettings}. */
public final class AuthCookies {

    private AuthCookies() {
    }

    public static ResponseCookie issue(RefreshCookieSettings settings, String rawToken) {
        return base(settings, rawToken).maxAge(settings.maxAge()).build();
    }

    public static ResponseCookie clear(RefreshCookieSettings settings) {
        return base(settings, "").maxAge(Duration.ZERO).build();
    }

    private static ResponseCookie.ResponseCookieBuilder base(RefreshCookieSettings settings, String value) {
        return ResponseCookie.from(settings.name(), value)
                .httpOnly(settings.httpOnly())
                .secure(settings.secure())
                .path(settings.path())
                .sameSite(settings.sameSite());
    }
}
