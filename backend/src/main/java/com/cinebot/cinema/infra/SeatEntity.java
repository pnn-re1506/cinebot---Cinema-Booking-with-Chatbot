package com.cinebot.cinema.infra;

import com.cinebot.common.domain.SeatType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "seats")
public class SeatEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private long roomId;

    @Column(name = "row_label", nullable = false)
    private String rowLabel;

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    @Column(name = "col_index", nullable = false)
    private int colIndex;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "seat_type", nullable = false, columnDefinition = "text")
    private SeatType seatType;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    protected SeatEntity() {
    }

    public SeatEntity(long roomId, String rowLabel, int seatNumber, int colIndex, SeatType seatType, boolean active) {
        this.roomId = roomId;
        this.rowLabel = rowLabel;
        this.seatNumber = seatNumber;
        this.colIndex = colIndex;
        this.seatType = seatType;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public long getRoomId() {
        return roomId;
    }

    public String getRowLabel() {
        return rowLabel;
    }

    public int getSeatNumber() {
        return seatNumber;
    }

    public int getColIndex() {
        return colIndex;
    }

    public SeatType getSeatType() {
        return seatType;
    }

    public boolean isActive() {
        return active;
    }
}
