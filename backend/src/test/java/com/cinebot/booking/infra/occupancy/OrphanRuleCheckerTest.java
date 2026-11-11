package com.cinebot.booking.infra.occupancy;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.booking.infra.occupancy.OrphanRuleChecker.Orphan;
import com.cinebot.common.domain.SeatType;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrphanRuleCheckerTest {

    @Test
    void matchesTheSharedFixture() throws IOException {
        for (JsonNode testCase : OrphanRuleChecker.fixtureCases()) {
            List<OrphanRuleChecker.RowState> rows = new ArrayList<>();
            for (JsonNode row : testCase.get("rows")) {
                rows.add(new OrphanRuleChecker.RowState(
                        row.get("label").asText(),
                        SeatType.valueOf(row.get("type").asText()),
                        row.get("state").asText()));
            }
            List<Orphan> expected = new ArrayList<>();
            for (JsonNode orphan : testCase.get("expected").get("orphanSeats")) {
                expected.add(new Orphan(orphan.get("row").asText(), orphan.get("seat").asInt()));
            }
            assertThat(OrphanRuleChecker.orphans(rows))
                    .as(testCase.get("id").asText())
                    .containsExactlyElementsOf(expected);
            assertThat(OrphanRuleChecker.orphans(rows).isEmpty())
                    .as(testCase.get("id").asText())
                    .isEqualTo(testCase.get("expected").get("valid").asBoolean());
        }
    }
}
