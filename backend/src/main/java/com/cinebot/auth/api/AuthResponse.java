package com.cinebot.auth.api;

import com.cinebot.user.api.MeResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, MeResponse user) {
}
