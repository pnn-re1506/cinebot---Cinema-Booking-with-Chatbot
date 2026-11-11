package com.cinebot.user.application;

import java.util.Optional;

/** Account use cases called by auth and by {@code /api/me}. */
public interface UserAccountService {

    ProfileView registerCustomer(NewCustomer customer);

    /**
     * @return empty when the email is unknown or the password does not match. Both cases take the encoder path.
     */
    Optional<ProfileView> verifyCredentials(String email, String rawPassword);

    ProfileView requireProfile(long userId);

    ProfileView updateProfile(long userId, ProfileUpdate update);
}
