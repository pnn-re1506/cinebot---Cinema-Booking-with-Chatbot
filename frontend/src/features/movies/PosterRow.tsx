import { ChevronLeft, ChevronRight } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import {
  Carousel,
  CarouselContent,
  CarouselItem,
  type CarouselApi,
} from "@/components/ui/carousel";
import { cn } from "@/components/ui/utils";
import type { Schemas } from "@/lib/api/types";
import { CatalogRouterLink } from "./CatalogRouterLink";
import { MovieCard } from "./MovieCard";
import { presentMovie } from "./presentMovie";
import { useCatalogLanguage } from "./useCatalogLanguage";

const focusRing =
  "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";
const REDUCED_MOTION_QUERY = "(prefers-reduced-motion: reduce)";

function prefersReducedMotion(): boolean {
  if (typeof window.matchMedia !== "function") {
    return false;
  }
  return window.matchMedia(REDUCED_MOTION_QUERY).matches;
}

function usePrefersReducedMotion(): boolean {
  const [reduced, setReduced] = useState(prefersReducedMotion);

  useEffect(() => {
    if (typeof window.matchMedia !== "function") {
      return;
    }
    const media = window.matchMedia(REDUCED_MOTION_QUERY);
    if (typeof media.addEventListener !== "function") {
      return;
    }
    const onChange = () => {
      setReduced(media.matches);
    };
    media.addEventListener("change", onChange);
    return () => {
      media.removeEventListener("change", onChange);
    };
  }, []);

  return reduced;
}

export function PosterRow({ movies }: { movies: Schemas["MovieSummary"][] }) {
  const { t } = useTranslation("catalog");
  const language = useCatalogLanguage();
  const reducedMotion = usePrefersReducedMotion();
  const [api, setApi] = useState<CarouselApi>();
  const [canScrollPrev, setCanScrollPrev] = useState(false);
  const [canScrollNext, setCanScrollNext] = useState(false);
  const options = useMemo(
    () => ({
      align: "start" as const,
      loop: false,
      slidesToScroll: "auto" as const,
      duration: reducedMotion ? 0 : 25,
      watchDrag: true,
    }),
    [reducedMotion],
  );

  useEffect(() => {
    if (!api) {
      return;
    }
    const sync = () => {
      setCanScrollPrev(api.canScrollPrev());
      setCanScrollNext(api.canScrollNext());
    };
    sync();
    api.on("select", sync);
    api.on("reInit", sync);
    return () => {
      api.off("select", sync);
      api.off("reInit", sync);
    };
  }, [api]);

  return (
    <Carousel
      opts={options}
      setApi={setApi}
      aria-label={t("home.posterRow")}
      aria-roledescription={t("home.roleCarousel")}
      className="mt-8"
    >
      <div className="mb-4 flex justify-end gap-2">
        <button
          type="button"
          className={cn(
            "border-border inline-flex size-11 items-center justify-center border disabled:opacity-50",
            focusRing,
          )}
          aria-label={t("home.previousPosters")}
          disabled={!canScrollPrev}
          onClick={() => api?.scrollPrev()}
        >
          <ChevronLeft aria-hidden="true" size={18} />
        </button>
        <button
          type="button"
          className={cn(
            "border-border inline-flex size-11 items-center justify-center border disabled:opacity-50",
            focusRing,
          )}
          aria-label={t("home.nextPosters")}
          disabled={!canScrollNext}
          onClick={() => api?.scrollNext()}
        >
          <ChevronRight aria-hidden="true" size={18} />
        </button>
      </div>
      <CarouselContent>
        {movies.map((movie, index) => (
          <CarouselItem
            key={movie.id}
            className="!basis-1/2 md:!basis-1/3 xl:!basis-1/6"
            aria-roledescription={t("home.roleSlide")}
            aria-label={t("home.slideLabel", {
              current: index + 1,
              total: movies.length,
              title: movie.title,
            })}
          >
            <MovieCard
              {...presentMovie(movie, language, t("movie.noSubtitles"))}
              renderLink={CatalogRouterLink}
            />
          </CarouselItem>
        ))}
      </CarouselContent>
    </Carousel>
  );
}
