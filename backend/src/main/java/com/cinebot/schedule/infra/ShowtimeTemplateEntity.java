package com.cinebot.schedule.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalTime;
import org.hibernate.annotations.Type;

@Entity
@Table(name = "showtime_templates")
public class ShowtimeTemplateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "movie_id", nullable = false)
    private long movieId;

    @Column(name = "room_id", nullable = false)
    private long roomId;

    @Type(WallClockTimeType.class)
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "days_of_week", nullable = false)
    private short daysOfWeek;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "is_seed", nullable = false)
    private boolean seed;

    protected ShowtimeTemplateEntity() {
    }

    public ShowtimeTemplateEntity(long movieId, long roomId, LocalTime startTime, short daysOfWeek, boolean seed) {
        this.movieId = movieId;
        this.roomId = roomId;
        this.startTime = startTime;
        this.daysOfWeek = daysOfWeek;
        this.active = true;
        this.seed = seed;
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

    public LocalTime getStartTime() {
        return startTime;
    }

    public short getDaysOfWeek() {
        return daysOfWeek;
    }

    public void setDaysOfWeek(short daysOfWeek) {
        this.daysOfWeek = daysOfWeek;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isSeed() {
        return seed;
    }
}
