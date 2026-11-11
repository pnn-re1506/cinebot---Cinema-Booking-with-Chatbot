package com.cinebot.pricing.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DayTypeResolverTest {

    private final PriceCalculator calculator = new PriceCalculator();

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void resolvesLocalDayTypeAndPrices(String id, JsonNode testCase) {
        PricingPolicy policy = PricingCases.policy(testCase.get("policyOverride"));
        DayPrices prices = calculator.prices(policy, PricingCases.instant(testCase.get("startsAt").asText()));
        JsonNode expected = testCase.get("expected");
        JsonNode expectedPrices = expected.get("prices");
        assertThat(prices.dayType().name()).isEqualTo(expected.get("dayType").asText());
        assertThat(prices.adult()).isEqualTo(expectedPrices.get("adult").asLong());
        assertThat(prices.student()).isEqualTo(expectedPrices.get("student").asLong());
        assertThat(prices.couple()).isEqualTo(expectedPrices.get("couple").asLong());
    }

    static Stream<Arguments> cases() {
        return arguments(PricingCases.root().get("dayTypeCases"));
    }

    private static Stream<Arguments> arguments(JsonNode cases) {
        List<Arguments> arguments = new ArrayList<>();
        for (JsonNode item : cases) {
            arguments.add(Arguments.of(item.get("id").asText(), item));
        }
        return arguments.stream();
    }
}
