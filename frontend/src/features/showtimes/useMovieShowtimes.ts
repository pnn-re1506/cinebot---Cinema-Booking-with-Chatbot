import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api/client";
import type { Schemas } from "@/lib/api/types";
import { cinemaDateISO } from "@/lib/dates";
import { catalogKeys } from "@/features/movies/queryKeys";
import { useCatalogLanguage } from "@/features/movies/useCatalogLanguage";

const ROLLING_DAYS = 7;

export function useMovieShowtimes(slug: string, enabled: boolean) {
  const language = useCatalogLanguage();
  const from = cinemaDateISO();
  return useQuery({
    queryKey: catalogKeys.showtimes(slug, from, ROLLING_DAYS, language),
    enabled: enabled && slug.length > 0,
    queryFn: async () => {
      const response = await api.get<Schemas["MovieShowtimes"]>(
        `/movies/${encodeURIComponent(slug)}/showtimes`,
        { params: { from, days: ROLLING_DAYS } },
      );
      return response.data;
    },
  });
}
