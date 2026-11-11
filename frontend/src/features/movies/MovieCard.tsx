import { Info } from "lucide-react";
import { useId, useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import type { Schemas } from "@/lib/api/types";
import { cn } from "@/components/ui/utils";
import { AgeBadge } from "./AgeBadge";
import type { CatalogLinkProps } from "./CatalogRouterLink";

export type MovieCardProps = {
  density?: "comfortable" | "compact";
  title: string;
  href: string;
  posterUrl: string;
  ageRating: Schemas["AgeRating"];
  durationLabel: string;
  genres: string[];
  country: string;
  audio: string;
  subtitle: string;
  comingSoon: boolean;
  releaseLabel?: string;
  renderLink: (props: CatalogLinkProps) => ReactNode;
};

const focusRing = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function MovieCard({
  density = "comfortable",
  title,
  href,
  posterUrl,
  ageRating,
  durationLabel,
  genres,
  country,
  audio,
  subtitle,
  comingSoon,
  releaseLabel,
  renderLink,
}: MovieCardProps) {
  const { t } = useTranslation("catalog");
  const titleId = useId();
  const infoId = useId();
  const [open, setOpen] = useState(false);

  return (
    <article data-open={open ? "true" : "false"} data-density={density} className="group relative">
      {renderLink({
        href,
        "aria-labelledby": titleId,
        "aria-describedby": infoId,
        className: cn("block", focusRing),
        children: (
          <>
            <div className="bg-muted relative aspect-[2/3] overflow-hidden">
              <img
                src={posterUrl}
                alt={title}
                className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105 motion-reduce:transition-none motion-reduce:group-hover:scale-100"
              />
              <span className="absolute top-2 left-2">
                <AgeBadge rating={ageRating} interactive={false} />
              </span>
              <div
                id={infoId}
                className={cn(
                  "bg-background/90 pointer-events-none absolute inset-x-0 bottom-0 flex translate-y-2 flex-col gap-1 p-3 opacity-0 transition-all duration-300",
                  "group-hover:translate-y-0 group-hover:opacity-100",
                  "group-focus-within:translate-y-0 group-focus-within:opacity-100",
                  "group-data-[open=true]:translate-y-0 group-data-[open=true]:opacity-100",
                  "motion-reduce:translate-y-0 motion-reduce:transition-none",
                )}
              >
                <InfoLine label={t("card.genres")} value={genres.join(", ")} />
                <InfoLine label={t("card.duration")} value={durationLabel} />
                <InfoLine label={t("card.country")} value={country} />
                <InfoLine label={t("card.audio")} value={audio} />
                <InfoLine label={t("card.subtitles")} value={subtitle} />
                <InfoLine label={t("card.age")} value={ageRating} />
                {comingSoon ? (
                  <p className="font-display-action text-primary mt-2 text-sm">
                    {t("card.release", { date: releaseLabel ?? "" })}
                  </p>
                ) : (
                  <p className="font-display-action bg-primary text-primary-foreground mt-2 py-2 text-center text-sm">
                    {t("card.book")}
                  </p>
                )}
              </div>
            </div>
            <h3 id={titleId} className={cn("font-display text-foreground mt-3", density === "compact" ? "text-base" : "text-lg")}>
              {title}
            </h3>
            <p className="font-label text-muted-foreground mt-1">{durationLabel}</p>
          </>
        ),
      })}
      <button
        type="button"
        className={cn(
          "border-border bg-background/80 text-foreground absolute top-2 right-2 z-10 inline-flex size-11 items-center justify-center border",
          focusRing,
        )}
        aria-expanded={open}
        aria-controls={infoId}
        aria-label={open ? t("card.hideDetails", { title }) : t("card.details", { title })}
        onClick={() => setOpen((current) => !current)}
      >
        <Info aria-hidden="true" size={16} />
      </button>
    </article>
  );
}

function InfoLine({ label, value }: { label: string; value: string }) {
  return (
    <p className="font-label text-foreground">
      <span className="text-muted-foreground">{label}: </span>
      {value}
    </p>
  );
}
