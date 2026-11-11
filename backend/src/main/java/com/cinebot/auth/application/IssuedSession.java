package com.cinebot.auth.application;

import com.cinebot.user.application.ProfileView;

/** Access token plus the raw refresh token. The raw value is only copied into the cookie. */
public record IssuedSession(String accessToken, long expiresIn, ProfileView user, String refreshToken) {
}
