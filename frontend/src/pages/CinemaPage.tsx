import { Clock, MapPin, Phone } from "lucide-react";
import { useTranslation } from "react-i18next";
import { CatalogEmpty, CatalogError } from "@/features/movies/CatalogStates";
import { QueryGate } from "@/features/movies/QueryGate";
import { useCinema } from "@/features/movies/queries";
import { Skeleton } from "@/components/ui/skeleton";

const focusRing = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function CinemaPage() {
  return (
    <QueryGate titleKey="common:pages.cinema">
      <CinemaScreen />
    </QueryGate>
  );
}

function CinemaScreen() {
  const { t } = useTranslation("catalog");
  const query = useCinema();

  if (query.isPending) {
    return (
      <main id="main" className="px-6 py-12 md:px-16">
        <div role="status" aria-label={t("cinema.loading")} className="flex flex-col gap-4">
          <Skeleton className="bg-muted h-12 w-1/2" />
          <Skeleton className="bg-muted h-40 w-full" />
        </div>
      </main>
    );
  }

  if (query.isError || !query.data) {
    return (
      <main id="main" className="px-6 py-12 md:px-16">
        <CatalogError error={query.error} onRetry={() => void query.refetch()} />
      </main>
    );
  }

  const cinema = query.data;
  return (
    <main id="main" className="px-6 py-12 md:px-16">
      <p className="font-label text-primary">{t("cinema.eyebrow")}</p>
      <h1 className="font-display text-foreground mt-2 text-4xl md:text-5xl">{cinema.name}</h1>
      <div className="border-border bg-card mt-8 border p-6">
        <dl className="grid gap-4 md:grid-cols-2">
          <div className="flex gap-3">
            <MapPin aria-hidden="true" className="text-primary mt-0.5 shrink-0" size={16} />
            <div>
              <dt className="font-label text-muted-foreground">{t("cinema.address")}</dt>
              <dd className="font-body text-foreground mt-1">{cinema.address}</dd>
            </div>
          </div>
          <div className="flex gap-3">
            <Phone aria-hidden="true" className="text-primary mt-0.5 shrink-0" size={16} />
            <div>
              <dt className="font-label text-muted-foreground">{t("cinema.hotline")}</dt>
              <dd className="mt-1">
                <a href={telHref(cinema.phone)} className={`font-body text-primary ${focusRing}`}>
                  {cinema.phone}
                </a>
              </dd>
            </div>
          </div>
          <div className="flex gap-3">
            <Clock aria-hidden="true" className="text-primary mt-0.5 shrink-0" size={16} />
            <div>
              <dt className="font-label text-muted-foreground">{t("cinema.hours")}</dt>
              <dd className="font-body text-foreground mt-1">{cinema.openingHours}</dd>
            </div>
          </div>
          {cinema.mapUrl ? (
            <div className="flex items-end">
              <a
                href={cinema.mapUrl}
                target="_blank"
                rel="noreferrer"
                className={`font-display-action text-primary inline-flex min-h-11 items-center ${focusRing}`}
              >
                {t("cinema.map")}
                <span className="sr-only"> {t("cinema.mapNewTab")}</span>
              </a>
            </div>
          ) : null}
        </dl>
      </div>
      <h2 className="font-display text-foreground mt-12 text-3xl">{t("cinema.rooms")}</h2>
      {cinema.rooms.length === 0 ? (
        <div className="mt-6">
          <CatalogEmpty message={t("cinema.emptyRooms")} />
        </div>
      ) : (
        <ul className="mt-6 grid gap-4 md:grid-cols-2">
          {cinema.rooms.map((room) => (
            <li key={room.id} className="border-border bg-card border p-5">
              <h3 className="font-display text-foreground text-2xl">{room.name}</h3>
              <p className="font-body text-foreground mt-3">{t("cinema.capacity", { count: room.capacityPeople })}</p>
              <p className="font-label text-muted-foreground mt-2">
                {t("cinema.singleSeats", { count: room.singleSeats })}
                {" · "}
                {t("cinema.coupleSeats", { count: room.coupleSeats })}
              </p>
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}

function telHref(phone: string): string {
  return `tel:${phone.replace(/[^\d+]/g, "")}`;
}
