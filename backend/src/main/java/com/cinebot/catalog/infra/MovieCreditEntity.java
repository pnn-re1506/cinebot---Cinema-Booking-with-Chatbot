package com.cinebot.catalog.infra;

import com.cinebot.catalog.domain.CreditRole;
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
@Table(name = "movie_credits")
public class MovieCreditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "movie_id", nullable = false)
    private long movieId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, columnDefinition = "text")
    private CreditRole role;

    @Column(name = "person_name", nullable = false)
    private String personName;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected MovieCreditEntity() {
    }

    public MovieCreditEntity(long movieId, CreditRole role, String personName, int sortOrder) {
        this.movieId = movieId;
        this.role = role;
        this.personName = personName;
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public long getMovieId() {
        return movieId;
    }

    public CreditRole getRole() {
        return role;
    }

    public String getPersonName() {
        return personName;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
