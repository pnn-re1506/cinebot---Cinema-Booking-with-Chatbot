import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api/client";
import type { Schemas } from "@/lib/api/types";
import { catalogKeys, type MovieListStatus } from "./queryKeys";
import { useCatalogLanguage } from "./useCatalogLanguage";

export function useMovies(status: MovieListStatus) {
  const language = useCatalogLanguage();
  return useQuery({
    queryKey: catalogKeys.movies(status, language),
    queryFn: async () => {
      const response = await api.get<Schemas["MovieSummary"][]>("/movies", { params: { status } });
      return response.data;
    },
  });
}

export function useMovie(slug: string) {
  const language = useCatalogLanguage();
  return useQuery({
    queryKey: catalogKeys.movie(slug, language),
    enabled: slug.length > 0,
    queryFn: async () => {
      const response = await api.get<Schemas["MovieDetail"]>(`/movies/${encodeURIComponent(slug)}`);
      return response.data;
    },
  });
}

export function useCinema() {
  const language = useCatalogLanguage();
  return useQuery({
    queryKey: catalogKeys.cinema(language),
    queryFn: async () => {
      const response = await api.get<Schemas["Cinema"]>("/cinema");
      return response.data;
    },
  });
}
