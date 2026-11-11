package com.cinebot.user.application;

/** Registration of a customer account. The email is normalised by the service. */
public record NewCustomer(String email, String password, String fullName, String phone, String preferredLocale) {
}
