package com.cinebot.pricing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class SnackDiscountTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void roundsFixturePrices(String id, JsonNode testCase) {
        long actual = SnackDiscount.discountedUnitPrice(testCase.get("unitPrice").asLong(), testCase.get("pct").asInt());
        assertThat(actual).isEqualTo(testCase.get("expected").asLong());
    }

    @Test
    void quantityBoundsAndLineCap() {
        assertThat(SnackDiscount.checkLines(List.of(new SnackLine("A", 10_000, 1)))).isEmpty();
        assertThat(SnackDiscount.checkLines(List.of(new SnackLine("A", 10_000, 10)))).isEmpty();
        assertThat(SnackDiscount.checkLines(lines(SnackDiscount.MAX_LINES))).isEmpty();
        assertThat(SnackDiscount.checkLines(List.of(new SnackLine("A", 10_000, 0))))
                .contains(SnackLimitViolation.QUANTITY_OUT_OF_RANGE);
        assertThat(SnackDiscount.checkLines(List.of(new SnackLine("A", 10_000, 11))))
                .contains(SnackLimitViolation.QUANTITY_OUT_OF_RANGE);
        assertThat(SnackDiscount.checkLines(lines(SnackDiscount.MAX_LINES + 1)))
                .contains(SnackLimitViolation.TOO_MANY_LINES);
    }

    @Test
    void smallPricesFollowTheIntegerFormula() {
        assertThat(SnackDiscount.discountedUnitPrice(1_000, 15)).isZero();
        assertThat(SnackDiscount.discountedUnitPrice(2_000, 15)).isEqualTo(1_000L);
        assertThat(SnackDiscount.discountedUnitPrice(1_500, 0)).isEqualTo(1_000L);
    }

    @Test
    void negativePriceAndPercentAreRejected() {
        assertThatThrownBy(() -> new SnackLine("A", -1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SnackDiscount.discountedUnitPrice(10_000, -1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SnackDiscount.discountedUnitPrice(10_000, 101)).isInstanceOf(IllegalArgumentException.class);
    }

    @RepeatedTest(200)
    void discountedPriceIsAMultipleOfOneThousandAndNotAboveTheListPrice(RepetitionInfo info) {
        Random random = new Random(19L + info.getCurrentRepetition());
        long price = random.nextBoolean() ? 1_000L * random.nextInt(1, 5_001) : random.nextLong(0, 5_000_000);
        int percent = random.nextInt(0, 101);
        long discounted = SnackDiscount.discountedUnitPrice(price, percent);
        assertThat(discounted % SnackDiscount.ROUND_TO).isZero();
        assertThat(discounted).isBetween(0L, price);
        if (percent == 0 && price % SnackDiscount.ROUND_TO == 0) {
            assertThat(discounted).isEqualTo(price);
        }
    }

    static Stream<Arguments> cases() {
        JsonNode cases = PricingCases.root().get("snackDiscountCases");
        List<Arguments> arguments = new ArrayList<>();
        for (JsonNode item : cases) {
            arguments.add(Arguments.of(item.get("id").asText(), item));
        }
        return arguments.stream();
    }

    private static List<SnackLine> lines(int count) {
        List<SnackLine> lines = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            lines.add(new SnackLine("S" + index, 10_000, 1));
        }
        return lines;
    }
}
