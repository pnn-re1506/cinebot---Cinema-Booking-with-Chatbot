package com.cinebot.catalog.infra;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class SnackLocaleId implements Serializable {

    @Column(name = "snack_id")
    private long snackId;

    @Column(name = "locale")
    private String locale;

    protected SnackLocaleId() {
    }

    public SnackLocaleId(long snackId, String locale) {
        this.snackId = snackId;
        this.locale = locale;
    }

    public long getSnackId() {
        return snackId;
    }

    public String getLocale() {
        return locale;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SnackLocaleId that)) {
            return false;
        }
        return snackId == that.snackId && Objects.equals(locale, that.locale);
    }

    @Override
    public int hashCode() {
        return Objects.hash(snackId, locale);
    }
}
