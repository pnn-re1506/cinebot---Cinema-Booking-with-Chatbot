package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "snacks")
public class SnackEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private long price;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "is_combo", nullable = false)
    private boolean combo;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "is_seed", nullable = false)
    private boolean seed;

    protected SnackEntity() {
    }

    public SnackEntity(String code, long price, String imageUrl, boolean combo, boolean active, int sortOrder, boolean seed) {
        this.code = code;
        this.price = price;
        this.imageUrl = imageUrl;
        this.combo = combo;
        this.active = active;
        this.sortOrder = sortOrder;
        this.seed = seed;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public long getPrice() {
        return price;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isCombo() {
        return combo;
    }

    public boolean isActive() {
        return active;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isSeed() {
        return seed;
    }
}
