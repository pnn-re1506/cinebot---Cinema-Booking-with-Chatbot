package com.cinebot.membership.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cinebot.support.SharedFixtures;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MembershipPolicyTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void followsFixture(String id, JsonNode scenario) {
        JsonNode rules = scenario.get("policy") == null ? policyNode() : scenario.get("policy");
        MembershipPolicy policy = policy(rules);
        List<LedgerEntry> ledger = List.of();
        Instant vipSince = null;
        Instant vipUntil = null;
        for (JsonNode step : scenario.get("steps")) {
            Instant at = instant(step.get("at").asText());
            String action = step.get("action").asText();
            MembershipOutcome outcome = apply(policy, ledger, vipSince, vipUntil, step, at, action);
            if (!action.equals("CHECK")) {
                ledger = outcome.ledger();
                vipSince = outcome.vipSince();
                vipUntil = outcome.vipUntil();
            }
            assertStep(step.get("expect"), outcome);
        }
    }

    @Test
    void pointsRoundDown() {
        MembershipPolicy policy = new MembershipPolicy(5, 50_000, 1);
        assertThat(policy.pointsForTickets(99)).isEqualTo(4L);
        assertThat(policy.pointsForTickets(1)).isZero();
        assertThat(policy.pointsForTickets(0)).isZero();
    }

    @Test
    void secondRefundIsRejected() {
        MembershipPolicy policy = new MembershipPolicy(5, 50_000, 1);
        Instant at = instant("2026-03-01T20:00:00+07:00");
        MembershipOutcome earned = policy.confirm(List.of(), null, null, at, true, 200_000, "b1");
        MembershipOutcome reversed = policy.refund(earned.ledger(), earned.vipSince(), earned.vipUntil(), at.plusSeconds(60), "b1");
        assertThat(reversed.ledgerEntry().points()).isEqualTo(-10_000L);
        assertThat(reversed.vipUntil()).isNull();
        assertThatThrownBy(() -> policy.refund(reversed.ledger(), reversed.vipSince(), reversed.vipUntil(), at.plusSeconds(120), "b1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("NO_OPEN_EARN");
    }

    @Test
    void evaluationSkipsAMemberWhoIsNotVip() {
        MembershipPolicy policy = new MembershipPolicy(5, 50_000, 1);
        Instant at = instant("2026-03-02T01:00:00+07:00");
        MembershipOutcome outcome = policy.evaluate(List.of(), null, null, at);
        assertThat(outcome.event()).isNull();
        assertThat(outcome.vip()).isFalse();
        assertThat(outcome.qualifyingPoints()).isZero();
    }

    static Stream<Arguments> cases() throws Exception {
        JsonNode root = SharedFixtures.readTree("membership-cases.json");
        List<Arguments> arguments = new ArrayList<>();
        for (JsonNode item : root.get("cases")) {
            arguments.add(Arguments.of(item.get("id").asText(), item));
        }
        return arguments.stream();
    }

    private static JsonNode policyNode() {
        try {
            return SharedFixtures.readTree("membership-cases.json").get("policy");
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static MembershipPolicy policy(JsonNode rules) {
        return new MembershipPolicy(
                rules.get("pointsRatePct").asInt(),
                rules.get("vipThresholdPoints").asLong(),
                rules.get("validityYears").asInt());
    }

    private static MembershipOutcome apply(
            MembershipPolicy policy,
            List<LedgerEntry> ledger,
            Instant vipSince,
            Instant vipUntil,
            JsonNode step,
            Instant at,
            String action) {
        return switch (action) {
            case "CONFIRM_BOOKING" -> policy.confirm(
                    ledger,
                    vipSince,
                    vipUntil,
                    at,
                    step.get("memberBooking").asBoolean(),
                    step.get("ticketSubtotal").asLong(),
                    step.get("bookingRef").asText());
            case "REFUND_BOOKING" -> policy.refund(ledger, vipSince, vipUntil, at, step.get("bookingRef").asText());
            case "EVALUATE_VIP" -> policy.evaluate(ledger, vipSince, vipUntil, at);
            case "CHECK" -> policy.inspect(ledger, vipSince, vipUntil, at);
            default -> throw new IllegalStateException(action);
        };
    }

    private static void assertStep(JsonNode expect, MembershipOutcome outcome) {
        if (expect.has("qualifyingPoints")) {
            assertThat(outcome.qualifyingPoints()).isEqualTo(expect.get("qualifyingPoints").asLong());
        }
        if (expect.has("isVip")) {
            assertThat(outcome.vip()).isEqualTo(expect.get("isVip").asBoolean());
        }
        if (expect.has("vipSince")) {
            assertThat(outcome.vipSince()).isEqualTo(instantOrNull(expect.get("vipSince")));
        }
        if (expect.has("vipUntil")) {
            assertThat(outcome.vipUntil()).isEqualTo(instantOrNull(expect.get("vipUntil")));
        }
        if (expect.has("event")) {
            JsonNode event = expect.get("event");
            if (event.isNull()) {
                assertThat(outcome.event()).isNull();
            } else {
                assertThat(outcome.event()).isEqualTo(VipEvent.valueOf(event.asText()));
            }
        }
        if (expect.has("pointsEarned")) {
            JsonNode points = expect.get("pointsEarned");
            if (points.isNull()) {
                assertThat(outcome.pointsEarned()).isNull();
            } else {
                assertThat(outcome.pointsEarned()).isEqualTo(points.asLong());
            }
        }
        if (expect.has("ledgerEntry")) {
            assertLedger(expect.get("ledgerEntry"), outcome.ledgerEntry());
        }
    }

    private static void assertLedger(JsonNode expected, LedgerEntry actual) {
        if (expected.isNull()) {
            assertThat(actual).isNull();
            return;
        }
        assertThat(actual).isNotNull();
        assertThat(actual.type()).isEqualTo(LedgerType.valueOf(expected.get("type").asText()));
        assertThat(actual.points()).isEqualTo(expected.get("points").asLong());
        assertThat(actual.expiresAt()).isEqualTo(instant(expected.get("expiresAt").asText()));
    }

    private static Instant instantOrNull(JsonNode node) {
        return node.isNull() ? null : instant(node.asText());
    }

    private static Instant instant(String text) {
        return OffsetDateTime.parse(text).toInstant();
    }
}
