package com.cinebot.user.application;

/** Fields a member may change. Email is not part of the update (contract {@code updateMe}). */
public record ProfileUpdate(String fullName, String phone, String preferredLocale) {
}
