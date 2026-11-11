package com.cinebot.user.domain;

import java.util.regex.Pattern;

/** Vietnamese mobile numbers (BR-20). */
public final class PhoneNumbers {

    public static final String PATTERN = "^(0|\\+84)(3|5|7|8|9)[0-9]{8}$";

    private static final Pattern COMPILED = Pattern.compile(PATTERN);

    private PhoneNumbers() {
    }

    public static boolean isValid(String phone) {
        return phone != null && COMPILED.matcher(phone).matches();
    }
}
