package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "snack_translations")
public class SnackTranslationEntity {

    @EmbeddedId
    private SnackLocaleId id;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    protected SnackTranslationEntity() {
    }

    public SnackTranslationEntity(long snackId, String locale, String name, String description) {
        this.id = new SnackLocaleId(snackId, locale);
        this.name = name;
        this.description = description;
    }

    public long getSnackId() {
        return id.getSnackId();
    }

    public String getLocale() {
        return id.getLocale();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
