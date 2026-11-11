import { Play, Ticket } from "lucide-react";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useSearchParams } from "react-router";
import { Skeleton } from "@/components/ui/skeleton";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import type { Schemas } from "@/lib/api/types";
import { formatDayMonth, formatDuration } from "@/lib/dates";
import { AgeBadge } from "@/features/movies/AgeBadge";
import { CatalogEmpty, CatalogError } from "@/features/movies/CatalogStates";
import { CatalogRouterLink } from "@/features/movies/CatalogRouterLink";
import { MovieCard } from "@/features/movies/MovieCard";
import { presentMovie } from "@/features/movies/presentMovie";
import { QueryGate } from "@/features/movies/QueryGate";
import { useMovies } from "@/features/movies/queries";
import { TrailerDialog } from "@/features/movies/TrailerDialog";
import { useCatalogLanguage } from "@/features/movies/useCatalogLanguage";
import { cn } from "@/components/ui/utils";

const focusRing = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function HomePage() {
  return (
    <QueryGate titleKey="common:pages.home">
      <HomeScreen />
    </QueryGate>
  );
}

function HomeScreen() {
  const { t } = useTranslation("catalog");
  const [params, setParams] = useSearchParams();
  const comingSoon = params.get("tab") === "coming-soon";
  const status = comingSoon ? "COMING_SOON" : "NOW_SHOWING";
  const query = useMovies(status);

  function selectTab(value: string) {
    if (value === "coming-soon") {
      setParams({ tab: "coming-soon" });
    } else {
      setParams({});
    }
  }

  return (
    <main id="main" className="px-6 py-12 md:px-16">
      <Tabs value={comingSoon ? "coming-soon" : "now-showing"} onValueChange={selectTab}>
        <TabsList aria-label={t("home.tabs")} className="bg-transparent h-auto w-fit justify-start gap-2 rounded-none p-0">
          <TabsTrigger
            value="now-showing"
            className="font-display-action data-[state=active]:!bg-primary data-[state=active]:!text-primary-foreground min-h-11 rounded-sm px-4"
          >
            {t("home.nowShowing")}
          </TabsTrigger>
          <TabsTrigger
            value="coming-soon"
            className="font-display-action data-[state=active]:!bg-primary data-[state=active]:!text-primary-foreground min-h-11 rounded-sm px-4"
          >
            {t("home.comingSoon")}
          </TabsTrigger>
        </TabsList>
      </Tabs>
      <h1 className="font-display text-foreground mt-6 text-4xl md:text-5xl">
        {comingSoon ? t("home.comingSoon") : t("home.nowShowing")}
      </h1>
      {query.isPending ? <HomeLoading label={t("home.loading")} /> : null}
      {query.isError ? <CatalogError error={query.error} onRetry={() => void query.refetch()} /> : null}
      {query.data ? <MovieBrowser key={status} movies={query.data} /> : null}
    </main>
  );
}

function HomeLoading({ label }: { label: string }) {
  return (
    <div role="status" aria-label={label} className="mt-8">
      <Skeleton className="bg-muted mb-8 h-80 w-full" />
      <div className="grid grid-cols-2 gap-4 md:grid-cols-3 lg:grid-cols-6">
        {Array.from({ length: 6 }, (_, index) => (
          <Skeleton key={index} className="bg-muted aspect-[2/3] w-full" />
        ))}
      </div>
    </div>
  );
}

function MovieBrowser({ movies }: { movies: Schemas["MovieSummary"][] }) {
  const { t } = useTranslation("catalog");
  const language = useCatalogLanguage();
  const [genre, setGenre] = useState<string>("all");
  const [trailer, setTrailer] = useState<{ id: string; title: string } | null>(null);
  const genres = uniqueGenres(movies);
  const visible = genre === "all" ? movies : movies.filter((movie) => movie.genres.some((item) => item.code === genre));
  const hero = movies[0];

  if (!hero) {
    return (
      <div className="mt-8">
        <CatalogEmpty message={t("home.empty")} />
      </div>
    );
  }

  return (
    <div className="mt-8">
      <Hero movie={hero} posters={movies.slice(1, 4)} onWatchTrailer={(id, title) => setTrailer({ id, title })} />
      <div className="mt-10 flex flex-wrap items-center justify-end gap-2">
        <div role="group" aria-label={t("home.genres")} className="flex flex-wrap gap-2">
          <GenreChip pressed={genre === "all"} onClick={() => setGenre("all")}>
            {t("home.allGenres")}
          </GenreChip>
          {genres.map((item) => (
            <GenreChip key={item.code} pressed={genre === item.code} onClick={() => setGenre(item.code)}>
              {item.name}
            </GenreChip>
          ))}
        </div>
      </div>
      {visible.length === 0 ? (
        <div className="mt-8">
          <CatalogEmpty message={t("home.emptyGenre")} />
        </div>
      ) : (
        <ul className="mt-8 grid grid-cols-2 gap-4 md:grid-cols-3 lg:grid-cols-6">
          {visible.map((movie) => (
            <li key={movie.id}>
              <MovieCard
                {...presentMovie(movie, language, t("movie.noSubtitles"))}
                renderLink={CatalogRouterLink}
              />
            </li>
          ))}
        </ul>
      )}
      <TrailerDialog
        youtubeId={trailer?.id ?? null}
        title={trailer?.title ?? ""}
        open={trailer !== null}
        onOpenChange={(open) => {
          if (!open) setTrailer(null);
        }}
      />
    </div>
  );
}

function Hero({
  movie,
  posters,
  onWatchTrailer,
}: {
  movie: Schemas["MovieSummary"];
  posters: Schemas["MovieSummary"][];
  onWatchTrailer: (youtubeId: string, title: string) => void;
}) {
  const { t } = useTranslation("catalog");
  const language = useCatalogLanguage();
  const image = movie.backdropUrl ?? movie.posterUrl;
  return (
    <section className="border-border relative min-h-[28rem] overflow-hidden border">
      <img src={image} alt="" className="absolute inset-0 h-full w-full object-cover" />
      <div className="from-background via-background/75 absolute inset-0 bg-gradient-to-r to-transparent" />
      <div className="from-background absolute inset-0 bg-gradient-to-t via-transparent to-transparent" />
      <div className="relative flex min-h-[28rem] max-w-2xl flex-col justify-end px-6 py-10 md:px-10">
        <div className="mb-4 flex flex-wrap items-center gap-3">
          <AgeBadge rating={movie.ageRating} />
          <p className="font-label text-muted-foreground">{formatDuration(movie.durationMin, language)}</p>
        </div>
        <h2 className="font-display text-foreground text-5xl md:text-7xl">{movie.title}</h2>
        {movie.directors.length > 0 ? (
          <p className="font-body text-muted-foreground mt-3">{t("home.directedBy", { name: movie.directors.join(", ") })}</p>
        ) : null}
        <p className="font-label text-muted-foreground mt-2">{movie.genres.map((genre) => genre.name).join(", ")}</p>
        <p className="font-body text-muted-foreground mt-4 line-clamp-2 max-w-md">{movie.synopsis}</p>
        <div className="mt-6 flex flex-wrap items-center gap-3">
          {movie.status === "NOW_SHOWING" ? (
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
          ) : (
            <p className="font-label text-primary">{t("card.release", { date: formatDayMonth(movie.releaseDate, language) })}</p>
          )}
          {movie.trailerYoutubeId ? (
            <button
              type="button"
              className={cn("border-border font-display-action inline-flex min-h-11 items-center gap-2 border px-5", focusRing)}
              onClick={() => onWatchTrailer(movie.trailerYoutubeId ?? "", movie.title)}
            >
              <Play aria-hidden="true" size={16} />
              {t("home.watchTrailer")}
            </button>
          ) : null}
        </div>
      </div>
      {posters.length > 0 ? (
        <div className="absolute right-8 bottom-8 hidden gap-3 lg:flex" role="group" aria-label={t("home.morePosters")}>
          {posters.map((poster) => (
            <Link key={poster.id} to={`/movies/${poster.slug}`} className={cn("block w-20", focusRing)}>
              <img src={poster.posterUrl} alt={poster.title} className="aspect-[2/3] w-full object-cover opacity-70 hover:opacity-100" />
            </Link>
          ))}
        </div>
      ) : null}
    </section>
  );
}

function GenreChip({
  pressed,
  onClick,
  children,
}: {
  pressed: boolean;
  onClick: () => void;
  children: string;
}) {
  return (
    <button
      type="button"
      aria-pressed={pressed}
      onClick={onClick}
      className={cn(
        "font-label min-h-11 border px-3 text-xs",
        pressed ? "border-primary bg-primary text-primary-foreground" : "border-border text-muted-foreground",
        focusRing,
      )}
    >
      {children}
    </button>
  );
}

function uniqueGenres(movies: Schemas["MovieSummary"][]): Schemas["Genre"][] {
  const genres = new Map<string, Schemas["Genre"]>();
  for (const movie of movies) {
    for (const genre of movie.genres) {
      if (!genres.has(genre.code)) {
        genres.set(genre.code, genre);
      }
    }
  }
  return [...genres.values()].sort((left, right) => left.name.localeCompare(right.name, "vi"));
}
