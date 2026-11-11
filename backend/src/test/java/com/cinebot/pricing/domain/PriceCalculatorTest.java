package com.cinebot.pricing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PriceCalculatorTest {

    private final PriceCalculator calculator = new PriceCalculator();

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void pricesBookingFromFixture(String id, JsonNode testCase) {
        PricingPolicy policy = PricingCases.policy(null);
        List<SnackLine> snacks = new ArrayList<>();
        for (JsonNode snack : testCase.get("snacks")) {
            snacks.add(new SnackLine(snack.get("code").asText(), snack.get("unitPrice").asLong(), snack.get("quantity").asInt()));
        }
        JsonNode quantities = testCase.get("quantities");
        BookingPrice price = calculator.quote(
                policy,
                PricingCases.instant(testCase.get("startsAt").asText()),
                quantities.get("adult").asInt(),
                quantities.get("student").asInt(),
                quantities.get("couple").asInt(),
                snacks,
                testCase.get("isVip").asBoolean());
        JsonNode expected = testCase.get("expected");
        assertThat(price.dayType().name()).isEqualTo(expected.get("dayType").asText());
        assertThat(price.ticketSubtotal()).isEqualTo(expected.get("ticketSubtotal").asLong());
        assertThat(price.snackSubtotal()).isEqualTo(expected.get("snackSubtotal").asLong());
        assertThat(price.snackDiscount()).isEqualTo(expected.get("snackDiscount").asLong());
        assertThat(price.total()).isEqualTo(expected.get("total").asLong());
        assertThat(price.pointsIfMember()).isEqualTo(expected.get("pointsIfMember").asLong());
        assertThat(price.snackLines()).hasSize(expected.get("snackLines").size());
        for (int index = 0; index < price.snackLines().size(); index++) {
            PricedSnackLine actual = price.snackLines().get(index);
            JsonNode line = expected.get("snackLines").get(index);
            assertThat(actual.code()).isEqualTo(line.get("code").asText());
            assertThat(actual.discountPct()).isEqualTo(line.get("discountPct").asInt());
            assertThat(actual.discountedUnitPrice()).isEqualTo(line.get("discountedUnitPrice").asLong());
            assertThat(actual.lineTotal()).isEqualTo(line.get("lineTotal").asLong());
        }
    }

    @Test
    void tooManySnackLinesAreRejected() {
        List<SnackLine> lines = new ArrayList<>();
        for (int index = 0; index <= SnackDiscount.MAX_LINES; index++) {
            lines.add(new SnackLine("S" + index, 10_000, 1));
        }
        PricingPolicy policy = PricingCases.policy(null);
        assertThatThrownBy(() -> calculator.quote(policy, PricingCases.instant("2026-11-10T19:00:00+07:00"), 1, 0, 0, lines, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(SnackLimitViolation.TOO_MANY_LINES.name());
    }

    static Stream<Arguments> cases() {
        JsonNode cases = PricingCases.root().get("bookingCases");
        List<Arguments> arguments = new ArrayList<>();
        for (JsonNode item : cases) {
            arguments.add(Arguments.of(item.get("id").asText(), item));
        }
        return arguments.stream();
    }
}
