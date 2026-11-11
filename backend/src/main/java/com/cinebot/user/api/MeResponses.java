package com.cinebot.user.api;

import com.cinebot.user.application.ProfileView;

public final class MeResponses {

    private MeResponses() {
    }

    public static MeResponse from(ProfileView profile) {
        return new MeResponse(
                profile.id(),
                profile.email(),
                profile.fullName(),
                profile.phone(),
                profile.preferredLocale(),
                profile.role(),
                profile.vip(),
                profile.vipUntil());
    }
}
