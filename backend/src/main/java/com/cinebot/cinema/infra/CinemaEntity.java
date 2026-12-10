package com.cinebot.cinema.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cinemas")
public class CinemaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column
    private String phone;

    @Column(nullable = false)
    private String timezone;

    @Column(name = "opening_hours")
    private String openingHours;

    @Column(name = "map_url")
    private String mapUrl;

    @Column(name = "is_seed", nullable = false)
    private boolean seed;

    protected CinemaEntity() {
    }

    public CinemaEntity(
            String name,
            String address,
            String phone,
            String timezone,
            String openingHours,
            String mapUrl,
            boolean seed) {
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.timezone = timezone;
        this.openingHours = openingHours;
        this.mapUrl = mapUrl;
        this.seed = seed;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }

    public String getTimezone() {
        return timezone;
    }

    public String getOpeningHours() {
        return openingHours;
    }

    public String getMapUrl() {
        return mapUrl;
    }

    public boolean isSeed() {
        return seed;
    }
}
