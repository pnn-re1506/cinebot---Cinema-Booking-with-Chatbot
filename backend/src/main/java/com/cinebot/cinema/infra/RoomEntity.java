package com.cinebot.cinema.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "rooms")
public class RoomEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cinema_id", nullable = false)
    private long cinemaId;

    @Column(nullable = false)
    private String name;

    @Column(name = "cleanup_minutes", nullable = false)
    private int cleanupMinutes;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "is_seed", nullable = false)
    private boolean seed;

    protected RoomEntity() {
    }

    public RoomEntity(long cinemaId, String name, int cleanupMinutes, boolean active, boolean seed) {
        this.cinemaId = cinemaId;
        this.name = name;
        this.cleanupMinutes = cleanupMinutes;
        this.active = active;
        this.seed = seed;
    }

    public Long getId() {
        return id;
    }

    public long getCinemaId() {
        return cinemaId;
    }

    public String getName() {
        return name;
    }

    public int getCleanupMinutes() {
        return cleanupMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isSeed() {
        return seed;
    }
}
