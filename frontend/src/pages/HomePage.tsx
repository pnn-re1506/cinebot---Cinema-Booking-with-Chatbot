import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { Skeleton } from "@/components/ui/skeleton";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { cn } from "@/components/ui/utils";
import type { Schemas } from "@/lib/api/types";
import { CatalogEmpty, CatalogError } from "@/features/movies/CatalogStates";
import { HeroCarousel } from "@/features/movies/HeroCarousel";
import { PosterRow } from "@/features/movies/PosterRow";
import { useMovies } from "@/features/movies/queries";
import { TrailerDialog } from "@/features/movies/TrailerDialog";

const focusRing =
  "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function HomePage() {
  const { t } = useTranslation("catalog");
  const [params, setParams] = useSearchParams();
  const comingSoon = params.get("tab") === "coming-soon";
  const status = comingSoon ? "COMING_SOON" : "NOW_SHOWING";
  const heroQuery = useMovies("NOW_SHOWING");
  const rowQuery = useMovies(status);
  const [trailer, setTrailer] = useState<{ id: string; title: string } | null>(null);
  const heroMovies = (heroQuery.data ?? []).filter((movie) => movie.status === "NOW_SHOWING");
  const heroReady = heroQuery.isSuccess && heroMovies.length > 0;

  function selectTab(value: string) {
    if (value === "coming-soon") {
      setParams({ tab: "coming-soon" });
    } else {
      setParams({});
    }
  }

  return (
    <main id="main" className="px-6 py-12 md:px-16">
      <HeroBlock
        query={heroQuery}
        movies={heroMovies}
        onWatchTrailer={(id, title) => setTrailer({ id, title })}
      />
      <Tabs value={comingSoon ? "coming-soon" : "now-showing"} onValueChange={selectTab}>
        <TabsList
          aria-label={t("home.tabs")}
          className="bg-transparent h-auto w-fit justify-start gap-2 rounded-none p-0"
        >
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
      <CatalogueTitle featured={heroReady}>
        {comingSoon ? t("home.comingSoon") : t("home.nowShowing")}
      </CatalogueTitle>
      <RowBlock query={rowQuery} />
      <TrailerDialog
        youtubeId={trailer?.id ?? null}
        title={trailer?.title ?? ""}
        open={trailer !== null}
        onOpenChange={(open) => {
          if (!open) {
            setTrailer(null);
          }
        }}
      />
    </main>
  );
}

function CatalogueTitle({ featured, children }: { featured: boolean; children: string }) {
  const className = "font-display text-foreground mt-6 text-4xl md:text-5xl";
  if (featured) {
    return <h2 className={className}>{children}</h2>;
  }
  return <h1 className={className}>{children}</h1>;
}

function HeroBlock({
  query,
  movies,
  onWatchTrailer,
}: {
  query: ReturnType<typeof useMovies>;
  movies: Schemas["MovieSummary"][];
  onWatchTrailer: (youtubeId: string, title: string) => void;
}) {
  const { t } = useTranslation("catalog");
  if (query.isPending) {
    return (
      <div role="status" aria-label={t("home.heroLoading")} className="mb-12">
        <Skeleton className="bg-muted h-80 w-full" />
      </div>
    );
  }
  if (query.isError) {
    return (
      <div className="mb-12">
        <CatalogError error={query.error} onRetry={() => void query.refetch()} />
      </div>
    );
  }
  if (movies.length === 0) {
    return null;
  }
  return (
    <div className="mb-12">
      <HeroCarousel movies={movies} onWatchTrailer={onWatchTrailer} />
    </div>
  );
}

function RowBlock({ query }: { query: ReturnType<typeof useMovies> }) {
  const { t } = useTranslation("catalog");
  if (query.isPending) {
    return <RowSkeleton label={t("home.loading")} />;
  }
  if (query.isError) {
    return (
      <div className="mt-8">
        <CatalogError error={query.error} onRetry={() => void query.refetch()} />
      </div>
    );
  }
  if (!query.data || query.data.length === 0) {
    return (
      <div className="mt-8">
        <CatalogEmpty message={t("home.empty")} />
      </div>
    );
  }
  return <MovieBrowser key={query.data[0]?.status ?? "catalogue"} movies={query.data} />;
}

function RowSkeleton({ label }: { label: string }) {
  return (
    <div role="status" aria-label={label} className="mt-8 flex gap-4 overflow-hidden">
      {Array.from({ length: 6 }, (_, index) => (
        <Skeleton key={index} className="bg-muted aspect-[2/3] w-40 shrink-0" />
      ))}
    </div>
  );
}

function MovieBrowser({ movies }: { movies: Schemas["MovieSummary"][] }) {
  const { t } = useTranslation("catalog");
  const [genre, setGenre] = useState("all");
  const genres = uniqueGenres(movies);
  const visible =
    genre === "all"
      ? movies
      : movies.filter((movie) => movie.genres.some((item) => item.code === genre));

  return (
    <div className="mt-8">
      <div className="flex flex-wrap items-center justify-end gap-2">
        <div role="group" aria-label={t("home.genres")} className="flex flex-wrap gap-2">
          <GenreChip pressed={genre === "all"} onClick={() => setGenre("all")}>
            {t("home.allGenres")}
          </GenreChip>
          {genres.map((item) => (
            <GenreChip
              key={item.code}
              pressed={genre === item.code}
              onClick={() => setGenre(item.code)}
            >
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
        <PosterRow key={genre} movies={visible} />
      )}
    </div>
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
        pressed
          ? "border-primary bg-primary text-primary-foreground"
          : "border-border text-muted-foreground",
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
