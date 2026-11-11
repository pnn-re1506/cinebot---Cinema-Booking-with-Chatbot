package com.cinebot.booking.infra.occupancy;

import com.cinebot.booking.application.SeatInventory;
import com.cinebot.booking.application.SeatInventoryUnavailableException;
import com.cinebot.cinema.application.LayoutSeat;
import com.cinebot.cinema.application.RoomLayout;
import com.cinebot.cinema.application.RoomLayoutService;
import com.cinebot.common.domain.SeatType;
import com.cinebot.common.domain.TicketType;
import com.cinebot.common.id.BookingCodeGenerator;
import com.cinebot.common.time.CinemaTime;
import com.cinebot.pricing.application.PriceQuote;
import com.cinebot.pricing.application.PricingService;
import com.cinebot.schedule.application.ScheduleQueryService;
import com.cinebot.schedule.application.ShowtimeInfo;
import com.cinebot.schedule.application.ShowtimeOccupancy;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sold seats plus live holds (BR-26, BR-07). Walk-in sales are one confirmed {@code ADMIN} booking.
 * That booking can exceed the customer cap of 8 units (BR-05) because it stands in for 15–35% of the room.
 */
@Service
public class JdbcShowtimeOccupancy implements ShowtimeOccupancy {

    private static final Logger log = LoggerFactory.getLogger(JdbcShowtimeOccupancy.class);
    private static final int CODE_ATTEMPTS = 5;

    private final JdbcTemplate jdbc;
    private final ScheduleQueryService showtimes;
    private final RoomLayoutService rooms;
    private final PricingService pricing;
    private final SeatInventory seatInventory;
    private final BookingCodeGenerator bookingCodes;
    private final SecureRandom secureRandom;
    private final CinemaTime cinemaTime;

    public JdbcShowtimeOccupancy(
            JdbcTemplate jdbc,
            ScheduleQueryService showtimes,
            RoomLayoutService rooms,
            PricingService pricing,
            SeatInventory seatInventory,
            BookingCodeGenerator bookingCodes,
            SecureRandom secureRandom,
            CinemaTime cinemaTime) {
        this.jdbc = jdbc;
        this.showtimes = showtimes;
        this.rooms = rooms;
        this.pricing = pricing;
        this.seatInventory = seatInventory;
        this.bookingCodes = bookingCodes;
        this.secureRandom = secureRandom;
        this.cinemaTime = cinemaTime;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Integer> unavailableUnits(Collection<Long> showtimeIds) {
        if (showtimeIds == null || showtimeIds.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = showtimeIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> sold = soldUnits(ids);
        Map<Long, Integer> result = new LinkedHashMap<>();
        for (Long id : ids) {
            result.put(id, saturate(sold.getOrDefault(id, 0L), held(id)));
        }
        return result;
    }

    @Override
    @Transactional
    public void simulateWalkIn(long showtimeId, long roomId, int percent, long seed) {
        ShowtimeInfo showtime = showtimes.findShowtime(showtimeId)
                .orElseThrow(() -> new IllegalStateException("showtime " + showtimeId));
        RoomLayout layout = rooms.getLayout(roomId);
        List<LayoutSeat> seats = WalkInSeatSelector.select(layout, percent, seed);
        if (seats.isEmpty()) {
            return;
        }
        PriceQuote quote = pricing.quote(showtime.startsAt());
        long subtotal = 0;
        for (LayoutSeat seat : seats) {
            subtotal += unitPrice(seat, quote);
        }
        Timestamp now = Timestamp.from(cinemaTime.now());
        UUID bookingId = insertBooking(showtimeId, subtotal, now);
        insertSeats(bookingId, showtimeId, seats, quote, now);
    }

    private UUID insertBooking(long showtimeId, long subtotal, Timestamp now) {
        DataIntegrityViolationException last = null;
        for (int attempt = 0; attempt < CODE_ATTEMPTS; attempt++) {
            UUID id = UUID.randomUUID();
            String code = bookingCodes.next();
            try {
                jdbc.update(
                        """
                        INSERT INTO bookings (
                            id, code, showtime_id, user_id, channel, access_token_hash, status,
                            hold_expires_at, customer_name, customer_phone, customer_email, locale,
                            ticket_subtotal, snack_subtotal, snack_discount, total, points_earned,
                            created_at, confirmed_at)
                        VALUES (?, ?, ?, NULL, 'ADMIN', ?, 'CONFIRMED',
                            NULL, NULL, NULL, NULL, 'vi',
                            ?, 0, 0, ?, 0,
                            ?, ?)
                        """,
                        id,
                        code,
                        showtimeId,
                        accessTokenHash(),
                        subtotal,
                        subtotal,
                        now,
                        now);
                return id;
            } catch (DataIntegrityViolationException ex) {
                last = ex;
                if (!isUniqueViolation(ex)) {
                    throw ex;
                }
            }
        }
        throw last;
    }

    private void insertSeats(UUID bookingId, long showtimeId, List<LayoutSeat> seats, PriceQuote quote, Timestamp now) {
        List<Object[]> bookingSeats = new ArrayList<>(seats.size());
        List<Object[]> soldSeats = new ArrayList<>(seats.size());
        for (LayoutSeat seat : seats) {
            TicketType ticketType = seat.seatType() == SeatType.COUPLE ? TicketType.COUPLE : TicketType.ADULT;
            long price = unitPrice(seat, quote);
            bookingSeats.add(new Object[] {bookingId, seat.id(), ticketType.name(), price});
            soldSeats.add(new Object[] {showtimeId, seat.id(), bookingId, now});
        }
        jdbc.batchUpdate(
                "INSERT INTO booking_seats (booking_id, seat_id, ticket_type, unit_price) VALUES (?, ?, ?, ?)",
                bookingSeats);
        jdbc.batchUpdate(
                "INSERT INTO sold_seats (showtime_id, seat_id, booking_id, sold_at) VALUES (?, ?, ?, ?)",
                soldSeats);
    }

    private Map<Long, Long> soldUnits(List<Long> ids) {
        String placeholders = String.join(", ", ids.stream().map(ignored -> "?").toList());
        String sql = "SELECT showtime_id, count(*) FROM sold_seats WHERE showtime_id IN ("
                + placeholders + ") GROUP BY showtime_id";
        Map<Long, Long> sold = new LinkedHashMap<>();
        jdbc.query(sql, rs -> {
            sold.put(rs.getLong(1), rs.getLong(2));
        }, ids.toArray());
        return sold;
    }

    private int held(long showtimeId) {
        try {
            long held = seatInventory.heldCount(showtimeId);
            if (held <= 0) {
                return 0;
            }
            return held > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) held;
        } catch (SeatInventoryUnavailableException ex) {
            log.warn("Held count unavailable for showtime {}", showtimeId);
            return 0;
        }
    }

    private static int saturate(long sold, int held) {
        long sum = sold + held;
        if (sum > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) sum;
    }

    private static long unitPrice(LayoutSeat seat, PriceQuote quote) {
        return seat.seatType() == SeatType.COUPLE ? quote.couple() : quote.adult();
    }

    private String accessTokenHash() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static boolean isUniqueViolation(DataIntegrityViolationException ex) {
        Throwable cause = ex.getMostSpecificCause();
        return cause instanceof java.sql.SQLException sql && "23505".equals(sql.getSQLState());
    }
}
