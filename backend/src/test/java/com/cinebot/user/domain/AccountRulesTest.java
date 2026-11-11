package com.cinebot.user.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class AccountRulesTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void passwordNeedsALetterAndADigitInsideTheLengthLimit() {
        assertThat(PasswordRules.isAcceptable("Passw0rd")).isTrue();
        assertThat(PasswordRules.isAcceptable("a".repeat(70) + "1")).isTrue();
        assertThat(PasswordRules.isAcceptable("abcdefg1")).isTrue();
        assertThat(PasswordRules.isAcceptable("abcdefgh")).isFalse();
        assertThat(PasswordRules.isAcceptable("12345678")).isFalse();
        assertThat(PasswordRules.isAcceptable("short1")).isFalse();
        assertThat(PasswordRules.isAcceptable("a".repeat(72) + "1")).isFalse();
        assertThat(PasswordRules.isAcceptable("é".repeat(40) + "1")).isFalse();
        assertThat(PasswordRules.isAcceptable(null)).isFalse();
    }

    @Test
    void phoneMatchesTheVietnameseMobilePattern() {
        assertThat(PhoneNumbers.PATTERN).isEqualTo("^(0|\\+84)(3|5|7|8|9)[0-9]{8}$");
        assertThat(PhoneNumbers.isValid("0912345678")).isTrue();
        assertThat(PhoneNumbers.isValid("+84912345678")).isTrue();
        assertThat(PhoneNumbers.isValid("0123456789")).isFalse();
        assertThat(PhoneNumbers.isValid("091234567")).isFalse();
        assertThat(PhoneNumbers.isValid("84912345678")).isFalse();
    }

    @Test
    void emailIsTrimmedAndLowerCased() {
        assertThat(EmailAddress.normalize("  Member@Cinebot.Demo ")).isEqualTo("member@cinebot.demo");
        assertThat(EmailAddress.looksValid("member@cinebot.demo")).isTrue();
        assertThat(EmailAddress.looksValid("not-an-email")).isFalse();
    }

    @Test
    void vipIsActiveOnlyInsideTheCurrentPeriod() {
        Instant start = OffsetDateTime.parse("2026-01-01T08:00:00+07:00").toInstant();
        Instant end = VipMembership.plusTwelveMonths(start, ZONE);
        assertThat(end).isEqualTo(OffsetDateTime.parse("2027-01-01T08:00:00+07:00").toInstant());
        assertThat(VipMembership.isVip(start, end, start)).isTrue();
        assertThat(VipMembership.isVip(start, end, end.minusSeconds(1))).isTrue();
        assertThat(VipMembership.isVip(start, end, end)).isFalse();
        assertThat(VipMembership.isVip(null, end, start)).isFalse();
        assertThat(VipMembership.isVip(start, null, start)).isFalse();
    }

    @Test
    void twelveMonthsFromALeapDayIsTheLastValidDay() {
        Instant start = OffsetDateTime.parse("2024-02-29T17:00:00+07:00").toInstant();
        assertThat(VipMembership.plusTwelveMonths(start, ZONE))
                .isEqualTo(OffsetDateTime.parse("2025-02-28T17:00:00+07:00").toInstant());
    }
}
