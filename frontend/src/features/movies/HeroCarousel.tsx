import { ChevronLeft, ChevronRight, Play, Ticket } from "lucide-react";
import { useState, type KeyboardEvent, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { cn } from "@/components/ui/utils";
import type { Schemas } from "@/lib/api/types";
import { formatDuration } from "@/lib/dates";
import { AgeBadge } from "./AgeBadge";
import { useCatalogLanguage } from "./useCatalogLanguage";

const focusRing =
  "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function HeroCarousel({
  movies,
  onWatchTrailer,
}: {
  movies: Schemas["MovieSummary"][];
  onWatchTrailer: (youtubeId: string, title: string) => void;
}) {
  const { t } = useTranslation("catalog");
  const language = useCatalogLanguage();
  const [index, setIndex] = useState(0);
  const total = movies.length;
  const current = total === 0 ? 0 : Math.min(index, total - 1);
  const movie = movies[current];

  function move(delta: number) {
    setIndex((previous) => {
      const base = total === 0 ? 0 : Math.min(previous, total - 1);
      const next = base + delta;
      if (next < 0 || next > total - 1) {
        return base;
      }
      return next;
    });
  }

  function onKeyDown(event: KeyboardEvent<HTMLElement>) {
    if (event.altKey || event.ctrlKey || event.metaKey) {
      return;
    }
    if (event.key !== "ArrowLeft" && event.key !== "ArrowRight") {
      return;
    }
    event.preventDefault();
    move(event.key === "ArrowRight" ? 1 : -1);
  }

  if (!movie) {
    return null;
  }

  const trailerId = movie.trailerYoutubeId;
  const image = movie.backdropUrl ?? movie.posterUrl;
  const position = current + 1;

  return (
    <section
      aria-roledescription={t("home.roleCarousel")}
      aria-label={t("home.heroLabel")}
      onKeyDownCapture={onKeyDown}
      className="border-border relative min-h-[28rem] overflow-hidden border"
    >
      <img src={image} alt="" className="absolute inset-0 h-full w-full object-cover" />
      <div className="from-background via-background/75 absolute inset-0 bg-gradient-to-r to-transparent" />
      <div className="from-background absolute inset-0 bg-gradient-to-t via-transparent to-transparent" />
      <div className="relative flex min-h-[28rem] max-w-3xl flex-col justify-end px-6 py-10 md:px-10">
        <div
          role="group"
          aria-roledescription={t("home.roleSlide")}
          aria-label={t("home.slideLabel", { current: position, total, title: movie.title })}
          className="motion-safe:animate-in motion-safe:fade-in motion-safe:duration-200"
        >
          <div className="mb-4 flex flex-wrap items-center gap-3">
            <p className="font-label text-primary border border-primary/40 px-2 py-0.5 uppercase">
              {t("home.nowShowing")}
            </p>
            <AgeBadge rating={movie.ageRating} />
            <p className="font-label text-muted-foreground">
              {formatDuration(movie.durationMin, language)}
            </p>
          </div>
          <h1 className="font-display text-foreground text-6xl md:text-8xl">{movie.title}</h1>
          {movie.directors.length > 0 ? (
            <p className="font-body text-muted-foreground mt-3">
              {t("home.directedBy", { name: movie.directors.join(", ") })}
            </p>
          ) : null}
          {movie.genres.length > 0 ? (
            <p className="font-label text-muted-foreground mt-2">
              {movie.genres.map((genre) => genre.name).join(", ")}
            </p>
          ) : null}
          <p className="font-body text-muted-foreground mt-4 line-clamp-2 max-w-md">
            {movie.synopsis}
          </p>
          <div className="mt-6 flex flex-wrap items-center gap-3">
            <Link
              to={`/movies/${movie.slug}`}
              className={cn(
                "bg-primary text-primary-foreground font-display-action inline-flex min-h-11 items-center gap-2 px-6",
                focusRing,
              )}
            >
              <Ticket aria-hidden="true" size={16} />
              {t("home.bookTickets")}
            </Link>
            {trailerId ? (
              <button
                type="button"
                className={cn(
                  "border-border font-display-action inline-flex min-h-11 items-center gap-2 border px-5",
                  focusRing,
                )}
                onClick={() => onWatchTrailer(trailerId, movie.title)}
              >
                <Play aria-hidden="true" size={16} />
                {t("home.watchTrailer")}
              </button>
            ) : null}
          </div>
        </div>
        <div className="mt-8 flex flex-wrap items-center gap-2">
          <HeroControl
            label={t("home.previousMovie")}
            disabled={current === 0}
            onClick={() => move(-1)}
          >
            <ChevronLeft aria-hidden="true" size={18} />
          </HeroControl>
          <div role="group" aria-label={t("home.heroDots")} className="flex flex-wrap items-center">
            {movies.map((item, itemIndex) => {
              const itemPosition = itemIndex + 1;
              const selected = itemIndex === current;
              return (
                <button
                  key={item.id}
                  type="button"
                  className={cn("inline-flex size-11 items-center justify-center", focusRing)}
                  aria-label={t("home.showMovie", {
                    current: itemPosition,
                    total,
                    title: item.title,
                  })}
                  aria-current={selected ? "true" : undefined}
                  onClick={() => setIndex(itemIndex)}
                >
                  <span
                    aria-hidden="true"
                    className={cn(
                      "size-2 rounded-full",
                      selected ? "bg-primary" : "bg-muted-foreground",
                    )}
                  />
                </button>
              );
            })}
          </div>
          <HeroControl
            label={t("home.nextMovie")}
            disabled={current === total - 1}
            onClick={() => move(1)}
          >
            <ChevronRight aria-hidden="true" size={18} />
          </HeroControl>
        </div>
      </div>
    </section>
  );
}

function HeroControl({
  label,
  disabled,
  onClick,
  children,
}: {
  label: string;
  disabled: boolean;
  onClick: () => void;
  children: ReactNode;
}) {
  return (
    <button
      type="button"
      className={cn(
        "border-border inline-flex size-11 items-center justify-center border disabled:opacity-50",
        focusRing,
      )}
      aria-label={label}
      disabled={disabled}
      onClick={onClick}
    >
      {children}
    </button>
  );
}
