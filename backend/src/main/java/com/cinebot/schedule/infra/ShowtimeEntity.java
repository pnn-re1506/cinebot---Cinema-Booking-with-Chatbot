package com.cinebot.schedule.infra;

import com.cinebot.common.domain.ShowtimeStatus;
import com.cinebot.schedule.domain.ShowtimeSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "showtimes")
public class ShowtimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "movie_id", nullable = false)
    private long movieId;

    @Column(name = "room_id", nullable = false)
    private long roomId;

    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    @Column(name = "blocked_until", nullable = false)
    private Instant blockedUntil;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, columnDefinition = "text")
    private ShowtimeStatus status;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, columnDefinition = "text")
    private ShowtimeSource source;

    @Column(name = "template_id")
    private Long templateId;

    protected ShowtimeEntity() {
    }

    public ShowtimeEntity(
            long movieId,
            long roomId,
            Instant startsAt,
            Instant endsAt,
            Instant blockedUntil,
            ShowtimeStatus status,
            ShowtimeSource source,
            Long templateId) {
        this.movieId = movieId;
        this.roomId = roomId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.blockedUntil = blockedUntil;
        this.status = status;
        this.source = source;
        this.templateId = templateId;
    }

    public Long getId() {
        return id;
    }

    public long getMovieId() {
        return movieId;
    }

    public long getRoomId() {
        return roomId;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Instant getBlockedUntil() {
        return blockedUntil;
    }

    public ShowtimeStatus getStatus() {
        return status;
    }

    public ShowtimeSource getSource() {
        return source;
    }

    public Long getTemplateId() {
        return templateId;
    }
}
