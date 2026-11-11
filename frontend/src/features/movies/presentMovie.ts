import type { Schemas } from "@/lib/api/types";
import { formatDayMonth, formatDuration, type CatalogLanguage } from "@/lib/dates";
import { formatRegion, formatSpokenLanguage } from "./display";

export function presentMovie(movie: Schemas["MovieSummary"], language: CatalogLanguage, noSubtitles: string) {
  return {
    title: movie.title,
    href: `/movies/${movie.slug}`,
    posterUrl: movie.posterUrl,
    ageRating: movie.ageRating,
    durationLabel: formatDuration(movie.durationMin, language),
    genres: movie.genres.map((genre) => genre.name),
    country: formatRegion(movie.countryCode, language),
    audio: formatSpokenLanguage(movie.audioLanguage, language),
    subtitle: movie.subtitleLanguage ? formatSpokenLanguage(movie.subtitleLanguage, language) : noSubtitles,
    comingSoon: movie.status === "COMING_SOON",
    releaseLabel: formatDayMonth(movie.releaseDate, language),
  };
}
