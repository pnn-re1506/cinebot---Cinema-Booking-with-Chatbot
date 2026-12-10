package com.cinebot.catalog.infra;

import com.cinebot.common.domain.AgeRating;
import com.cinebot.common.domain.MovieStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "movies")
public class MovieEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(name = "original_title", nullable = false)
    private String originalTitle;

    @Column(name = "duration_min", nullable = false)
    private int durationMin;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "age_rating", nullable = false, columnDefinition = "text")
    private AgeRating ageRating;

    @Column(name = "country_code", nullable = false)
    private String countryCode;

    @Column(name = "audio_language", nullable = false)
    private String audioLanguage;

    @Column(name = "subtitle_language")
    private String subtitleLanguage;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(name = "release_offset_days")
    private Integer releaseOffsetDays;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, columnDefinition = "text")
    private MovieStatus status;

    @Column(name = "poster_url")
    private String posterUrl;

    @Column(name = "backdrop_url")
    private String backdropUrl;

    @Column(name = "trailer_youtube_id")
    private String trailerYoutubeId;

    @Column(name = "is_seed", nullable = false)
    private boolean seed;

    protected MovieEntity() {
    }

    public MovieEntity(
            String slug,
            String originalTitle,
            int durationMin,
            AgeRating ageRating,
            String countryCode,
            String audioLanguage,
            String subtitleLanguage,
            LocalDate releaseDate,
            Integer releaseOffsetDays,
            MovieStatus status,
            String posterUrl,
            String backdropUrl,
            String trailerYoutubeId,
            boolean seed) {
        this.slug = slug;
        this.originalTitle = originalTitle;
        this.durationMin = durationMin;
        this.ageRating = ageRating;
        this.countryCode = countryCode;
        this.audioLanguage = audioLanguage;
        this.subtitleLanguage = subtitleLanguage;
        this.releaseDate = releaseDate;
        this.releaseOffsetDays = releaseOffsetDays;
        this.status = status;
        this.posterUrl = posterUrl;
        this.backdropUrl = backdropUrl;
        this.trailerYoutubeId = trailerYoutubeId;
        this.seed = seed;
    }

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getOriginalTitle() {
        return originalTitle;
    }

    public int getDurationMin() {
        return durationMin;
    }

    public AgeRating getAgeRating() {
        return ageRating;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public String getAudioLanguage() {
        return audioLanguage;
    }

    public String getSubtitleLanguage() {
        return subtitleLanguage;
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public Integer getReleaseOffsetDays() {
        return releaseOffsetDays;
    }

    public MovieStatus getStatus() {
        return status;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public String getBackdropUrl() {
        return backdropUrl;
    }

    public String getTrailerYoutubeId() {
        return trailerYoutubeId;
    }

    public boolean isSeed() {
        return seed;
    }
}
