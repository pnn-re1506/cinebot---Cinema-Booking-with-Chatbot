package com.cinebot.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.booking.infra.occupancy.OrphanRuleChecker;
import com.cinebot.cinema.application.LayoutRow;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.common.domain.SeatType;
import com.cinebot.common.domain.ShowtimeStatus;
import com.cinebot.common.id.BookingCodeGenerator;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.schedule.application.ShowtimeOccupancy;
import com.cinebot.schedule.domain.ShowtimeSource;
import com.cinebot.schedule.infra.ShowtimeEntity;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class JdbcShowtimeOccupancyTest extends ScheduleIntegrationTest {

    @Autowired
    private ShowtimeOccupancy occupancy;

    @Test
    void walkInSalesStayInsideThePercentAndNeverOrphan() {
        String slug = uniqueSlug("walkin");
        long movieId = insertMovie(slug, 100, com.cinebot.common.domain.MovieStatus.NOW_SHOWING);
        long roomId = insertRoom(slug, 15);
        List<LayoutSeat> singles = insertSingleRow(roomId, "A", 10);
        List<LayoutSeat> gapped = new java.util.ArrayList<>();
        for (int number = 1; number <= 8; number++) {
            gapped.add(insertSeat(roomId, "B", number, SeatType.SINGLE, number != 4));
        }
        List<LayoutSeat> couples = new java.util.ArrayList<>();
        for (int number = 1; number <= 4; number++) {
            couples.add(insertSeat(roomId, "K", number, SeatType.COUPLE, true));
        }
        RoomLayout layout = registerRoom(roomId, slug, 15, List.of(
                new LayoutRow("A", SeatType.SINGLE, singles),
                new LayoutRow("B", SeatType.SINGLE, gapped),
                new LayoutRow("K", SeatType.COUPLE, couples)));
        int active = 10 + 7 + 4;
        int index = 0;
        for (long seed = 0; seed < 8; seed++) {
            for (int percent : List.of(15, 25, 35, 100)) {
                long showtimeId = showtime(movieId, roomId, Instant.parse("2041-06-01T02:00:00Z").plus(Duration.ofHours(index++ * 6L)));
                occupancy.simulateWalkIn(showtimeId, roomId, percent, seed);
                Set<Long> sold = soldIds(showtimeId);
                assertThat(sold).hasSize(com.cinebot.booking.infra.occupancy.WalkInSeatSelector.targetCount(active, percent));
                assertThat(OrphanRuleChecker.orphans(OrphanRuleChecker.fromLayout(layout, sold)))
                        .as("seed %s percent %s", seed, percent)
                        .isEmpty();
                assertThat(bookingCount(showtimeId)).isEqualTo(sold.isEmpty() ? 0 : 1);
            }
        }
    }

    @Test
    void sameSeedRepeatsSeatNumbersAndPricesFollowTheQuote() {
        String slug = uniqueSlug("price");
        long movieId = insertMovie(slug, 100, com.cinebot.common.domain.MovieStatus.NOW_SHOWING);
        long roomId = insertRoom(slug, 15);
        registerRoom(roomId, slug, 15, List.of(new LayoutRow("A", SeatType.SINGLE, insertSingleRow(roomId, "A", 8)),
                new LayoutRow("K", SeatType.COUPLE, List.of(
                        insertSeat(roomId, "K", 1, SeatType.COUPLE, true),
                        insertSeat(roomId, "K", 2, SeatType.COUPLE, true)))));
        LocalDate tuesday = LocalDate.of(2042, 1, 1);
        while (tuesday.getDayOfWeek() != DayOfWeek.TUESDAY) {
            tuesday = tuesday.plusDays(1);
        }
        Instant first = tuesday.atTime(18, 0).atZone(CinemaTime.ZONE).toInstant();
        Instant second = first.plus(Duration.ofDays(7));
        long left = showtime(movieId, roomId, first);
        long right = showtime(movieId, roomId, second);
        occupancy.simulateWalkIn(left, roomId, 50, 99L);
        occupancy.simulateWalkIn(right, roomId, 50, 99L);
        assertThat(seatNumbers(left)).isEqualTo(seatNumbers(right));

        var booking = jdbc.queryForMap(
                """
                SELECT id, code, channel, status, user_id, access_token_hash, ticket_subtotal, snack_subtotal,
                       snack_discount, total, points_earned
                FROM bookings WHERE showtime_id = ?
                """,
                left);
        assertThat(booking.get("channel")).isEqualTo("ADMIN");
        assertThat(booking.get("status")).isEqualTo("CONFIRMED");
        assertThat(booking.get("user_id")).isNull();
        assertThat(booking.get("code").toString()).hasSize(8);
        assertThat(booking.get("code").toString().chars().allMatch(ch -> BookingCodeGenerator.ALPHABET.indexOf(ch) >= 0)).isTrue();
        assertThat(booking.get("access_token_hash").toString()).matches("[0-9a-f]{64}");
        assertThat(((Number) booking.get("snack_subtotal")).longValue()).isZero();
        assertThat(((Number) booking.get("snack_discount")).longValue()).isZero();
        assertThat(((Number) booking.get("points_earned")).longValue()).isZero();
        UUID bookingId = booking.get("id") instanceof UUID uuid ? uuid : UUID.fromString(booking.get("id").toString());
        long subtotal = 0;
        for (var line : jdbc.queryForList(
                """
                SELECT s.seat_type, bs.ticket_type, bs.unit_price
                FROM booking_seats bs JOIN seats s ON s.id = bs.seat_id
                WHERE bs.booking_id = ?
                """,
                bookingId)) {
            long price = ((Number) line.get("unit_price")).longValue();
            subtotal += price;
            if ("COUPLE".equals(line.get("seat_type"))) {
                assertThat(line.get("ticket_type")).isEqualTo("COUPLE");
                assertThat(price).isEqualTo(100_000L);
            } else {
                assertThat(line.get("ticket_type")).isEqualTo("ADULT");
                assertThat(price).isEqualTo(45_000L);
            }
        }
        assertThat(((Number) booking.get("ticket_subtotal")).longValue()).isEqualTo(subtotal);
        assertThat(((Number) booking.get("total")).longValue()).isEqualTo(subtotal);
        holds.hold(left, 3);
        assertThat(occupancy.unavailableUnits(List.of(left)).get(left)).isEqualTo(seatNumbers(left).size() + 3);
    }

    private long showtime(long movieId, long roomId, Instant starts) {
        return showtimes.save(new ShowtimeEntity(
                movieId,
                roomId,
                starts,
                starts.plus(Duration.ofMinutes(100)),
                starts.plus(Duration.ofMinutes(115)),
                ShowtimeStatus.SCHEDULED,
                ShowtimeSource.MANUAL,
                null)).getId();
    }

    private Set<Long> soldIds(long showtimeId) {
        return new HashSet<>(jdbc.query(
                "SELECT seat_id FROM sold_seats WHERE showtime_id = ?",
                (rs, row) -> rs.getLong(1),
                showtimeId));
    }

    private Set<Integer> seatNumbers(long showtimeId) {
        return new HashSet<>(jdbc.query(
                """
                SELECT s.seat_number FROM sold_seats ss JOIN seats s ON s.id = ss.seat_id
                WHERE ss.showtime_id = ?
                """,
                (rs, row) -> rs.getInt(1),
                showtimeId));
    }

    private int bookingCount(long showtimeId) {
        return jdbc.queryForObject("SELECT count(*) FROM bookings WHERE showtime_id = ?", Integer.class, showtimeId);
    }
}
