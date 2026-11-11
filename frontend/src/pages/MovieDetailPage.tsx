import { ArrowLeft, Play } from "lucide-react";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { Skeleton } from "@/components/ui/skeleton";
import { CatalogError } from "@/features/movies/CatalogStates";
import { CatalogRouterLink } from "@/features/movies/CatalogRouterLink";
import { AgeBadge } from "@/features/movies/AgeBadge";
import { isNotFound } from "@/features/movies/problem";
import { QueryGate } from "@/features/movies/QueryGate";
import { useMovie } from "@/features/movies/queries";
import { TrailerDialog } from "@/features/movies/TrailerDialog";
import { useCatalogLanguage } from "@/features/movies/useCatalogLanguage";
import { DateStrip } from "@/features/showtimes/DateStrip";
import { ShowtimeList } from "@/features/showtimes/ShowtimeList";
import { useMovieShowtimes } from "@/features/showtimes/useMovieShowtimes";
import { formatRegion, formatSpokenLanguage } from "@/features/movies/display";
import { formatDateStripLabel, formatDuration, formatFullDate } from "@/lib/dates";
import { cn } from "@/components/ui/utils";

const focusRing = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function MovieDetailPage() {
  return (
    <QueryGate titleKey="common:pages.movieDetail">
      <MovieDetailScreen />
    </QueryGate>
  );
}

function MovieDetailScreen() {
  const { slug = "" } = useParams();
  const { t } = useTranslation("catalog");
  const movieQuery = useMovie(slug);
  const showtimesQuery = useMovieShowtimes(slug, movieQuery.data?.status === "NOW_SHOWING");

  if (movieQuery.isPending) {
    return (
      <main id="main" className="px-6 py-12 md:px-16">
        <div role="status" aria-label={t("movie.loading")} className="flex flex-col gap-4">
          <Skeleton className="bg-muted h-64 w-full" />
          <Skeleton className="bg-muted h-10 w-2/3" />
          <Skeleton className="bg-muted h-24 w-full" />
        </div>
      </main>
    );
  }

  if (movieQuery.isError && isNotFound(movieQuery.error)) {
    return (
      <main id="main" className="px-6 py-12 md:px-16">
        <h1 className="font-display text-foreground text-4xl md:text-5xl">{t("movie.notFound")}</h1>
        <p className="font-body text-muted-foreground mt-4 max-w-xl">{t("movie.notFoundHint")}</p>
        <Link to="/" className={cn("font-display-action text-primary mt-6 inline-flex min-h-11 items-center", focusRing)}>
          {t("movie.backHome")}
        </Link>
      </main>
    );
  }

  if (movieQuery.isError || !movieQuery.data) {
    return (
      <main id="main" className="px-6 py-12 md:px-16">
        <CatalogError error={movieQuery.error} onRetry={() => void movieQuery.refetch()} />
      </main>
    );
  }

  const movie = movieQuery.data;
  return (
    <main id="main">
      <MovieHero movie={movie} />
      <div className="px-6 py-12 md:px-16">
        <Synopsis text={movie.synopsis} />
        <Trailer movieTitle={movie.title} youtubeId={movie.trailerYoutubeId ?? null} />
        {movie.status === "NOW_SHOWING" ? (
          <Showtimes
            loading={showtimesQuery.isPending}
            error={showtimesQuery.isError ? showtimesQuery.error : null}
            onRetry={() => void showtimesQuery.refetch()}
            days={showtimesQuery.data?.days ?? []}
          />
        ) : (
          <ComingSoon releaseDate={movie.releaseDate} />
        )}
      </div>
    </main>
  );
}

function MovieHero({ movie }: { movie: NonNullable<ReturnType<typeof useMovie>["data"]> }) {
  const { t } = useTranslation("catalog");
  const language = useCatalogLanguage();
  const backdrop = movie.backdropUrl ?? movie.posterUrl;
  const subtitle = movie.subtitleLanguage ? formatSpokenLanguage(movie.subtitleLanguage, language) : t("movie.noSubtitles");
  return (
    <header className="relative">
      <div className="relative h-64 overflow-hidden">
        <img src={backdrop} alt="" className="h-full w-full object-cover" />
        <div className="from-background/40 to-background absolute inset-0 bg-gradient-to-b" />
        <Link
          to={movie.status === "COMING_SOON" ? "/?tab=coming-soon" : "/"}
          className={cn(
            "font-label text-foreground absolute top-4 left-6 inline-flex min-h-11 items-center gap-2",
            focusRing,
          )}
        >
          <ArrowLeft aria-hidden="true" size={16} />
          {t("movie.back")}
        </Link>
      </div>
      <div className="relative -mt-16 flex flex-col gap-6 px-6 md:flex-row md:px-16">
        <img
          src={movie.posterUrl}
          alt={movie.title}
          className="border-border aspect-[2/3] w-28 shrink-0 border object-cover md:w-40"
        />
        <div className="min-w-0">
          <h1 className="font-display text-foreground text-4xl md:text-6xl">{movie.title}</h1>
          {movie.originalTitle !== movie.title ? (
            <p className="font-label text-muted-foreground mt-2">{movie.originalTitle}</p>
          ) : null}
          <div className="mt-4 flex flex-wrap items-center gap-3">
            <AgeBadge rating={movie.ageRating} />
            <p className="font-label text-muted-foreground">{movie.genres.map((genre) => genre.name).join(", ")}</p>
          </div>
          <dl className="mt-6 grid gap-4 sm:grid-cols-2">
            <Fact label={t("movie.duration")} value={formatDuration(movie.durationMin, language)} />
            <Fact label={t("movie.country")} value={formatRegion(movie.countryCode, language)} />
            <Fact label={t("movie.audio")} value={formatSpokenLanguage(movie.audioLanguage, language)} />
            <Fact label={t("movie.subtitles")} value={subtitle} />
            {movie.directors.length > 0 ? <Fact label={t("movie.director")} value={movie.directors.join(", ")} /> : null}
            {movie.cast.length > 0 ? <Fact label={t("movie.cast")} value={movie.cast.join(", ")} /> : null}
            <Fact label={t("movie.releaseDate")} value={formatFullDate(movie.releaseDate, language)} />
          </dl>
        </div>
      </div>
    </header>
  );
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="font-label text-muted-foreground">{label}</dt>
      <dd className="font-body text-foreground mt-1">{value}</dd>
    </div>
  );
}

function Synopsis({ text }: { text: string }) {
  const { t } = useTranslation("catalog");
  const [expanded, setExpanded] = useState(false);
  return (
    <section className="mt-10 max-w-3xl" aria-labelledby="movie-synopsis">
      <h2 id="movie-synopsis" className="font-display text-foreground text-2xl">
        {t("movie.synopsis")}
      </h2>
      <p className={cn("font-body text-foreground mt-3", expanded ? "" : "line-clamp-5 md:line-clamp-none")}>{text}</p>
      <button
        type="button"
        className={cn("font-label text-primary mt-3 min-h-11 md:hidden", focusRing)}
        aria-expanded={expanded}
        onClick={() => setExpanded((current) => !current)}
      >
        {expanded ? t("movie.hideSynopsis") : t("movie.showSynopsis")}
      </button>
    </section>
  );
}

function Trailer({ movieTitle, youtubeId }: { movieTitle: string; youtubeId: string | null }) {
  const { t } = useTranslation("catalog");
  const [open, setOpen] = useState(false);
  return (
    <section className="mt-10 max-w-3xl" aria-labelledby="movie-trailer">
      <h2 id="movie-trailer" className="font-display text-foreground text-2xl">
        {t("movie.trailer")}
      </h2>
      {youtubeId ? (
        <button
          type="button"
          className={cn(
            "border-border bg-muted relative mt-4 flex aspect-video w-full items-center justify-center border",
            focusRing,
          )}
          onClick={() => setOpen(true)}
        >
          <Play aria-hidden="true" className="text-primary" size={18} />
          <span className="font-display-action text-foreground ml-2">{t("movie.playTrailer")}</span>
        </button>
      ) : (
        <p className="font-body text-muted-foreground mt-4">{t("movie.trailerUnavailable")}</p>
      )}
      <TrailerDialog youtubeId={youtubeId} title={movieTitle} open={open} onOpenChange={setOpen} />
    </section>
  );
}

function ComingSoon({ releaseDate }: { releaseDate: string }) {
  const { t } = useTranslation("catalog");
  const language = useCatalogLanguage();
  const date = formatFullDate(releaseDate, language);
  return (
    <section className="mt-12" aria-labelledby="movie-showtimes">
      <h2 id="movie-showtimes" className="font-display text-foreground text-2xl">
        {t("showtimes.heading")}
      </h2>
      <p className="font-body text-foreground mt-4">{t("showtimes.noneYet")}</p>
      <p className="font-body text-muted-foreground mt-2">{t("showtimes.noneYetHint", { date })}</p>
    </section>
  );
}

function Showtimes({
  days,
  loading,
  error,
  onRetry,
}: {
  days: { date: string; showtimes: Parameters<typeof ShowtimeList>[0]["slots"] }[];
  loading: boolean;
  error: unknown;
  onRetry: () => void;
}) {
  const { t } = useTranslation("catalog");
  const language = useCatalogLanguage();
  const [picked, setPicked] = useState<string | null>(null);
  const strip = days.map((day) => ({
    date: day.date,
    label: formatDateStripLabel(day.date, language),
    disabled: day.showtimes.length === 0,
  }));
  const selected = resolveSelectedDate(strip, picked);
  const slots = days.find((day) => day.date === selected)?.showtimes ?? [];

  return (
    <section className="mt-12" aria-labelledby="movie-showtimes">
      <h2 id="movie-showtimes" className="font-display text-foreground mb-4 text-2xl">
        {t("showtimes.heading")}
      </h2>
      {loading ? (
        <div role="status" aria-label={t("showtimes.loading")} className="flex gap-2">
          {Array.from({ length: 4 }, (_, index) => (
            <Skeleton key={index} className="bg-muted h-11 w-24" />
          ))}
        </div>
      ) : null}
      {error ? <CatalogError error={error} onRetry={onRetry} /> : null}
      {!loading && !error ? (
        <>
          <DateStrip days={strip} selectedDate={selected} onSelect={setPicked} />
          {slots.length === 0 ? (
            <p className="font-body text-muted-foreground mt-6">{t("showtimes.noneOnDay")}</p>
          ) : (
            <div className="mt-6">
              <ShowtimeList
                slots={slots}
                language={language}
                bookingHref={(showtimeId) => `/booking/${showtimeId}`}
                renderLink={CatalogRouterLink}
              />
            </div>
          )}
        </>
      ) : null}
    </section>
  );
}

function resolveSelectedDate(
  days: { date: string; disabled: boolean }[],
  picked: string | null,
): string | null {
  if (picked && days.some((day) => day.date === picked && !day.disabled)) {
    return picked;
  }
  return days.find((day) => !day.disabled)?.date ?? null;
}
