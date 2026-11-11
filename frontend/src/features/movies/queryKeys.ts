export type MovieListStatus = "NOW_SHOWING" | "COMING_SOON";

export const catalogKeys = {
  movies: (status: MovieListStatus, language: string) => ["catalog", "movies", status, language] as const,
  movie: (slug: string, language: string) => ["catalog", "movie", slug, language] as const,
  showtimes: (slug: string, from: string, days: number, language: string) =>
    ["catalog", "showtimes", slug, from, days, language] as const,
  cinema: (language: string) => ["catalog", "cinema", language] as const,
};
