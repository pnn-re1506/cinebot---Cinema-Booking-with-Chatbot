import { useId, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import type { Schemas } from "@/lib/api/types";
import { formatShowtimeTime, type CatalogLanguage } from "@/lib/dates";
import { cn } from "@/components/ui/utils";
import type { CatalogLinkProps } from "@/features/movies/CatalogRouterLink";
import { isBookable } from "./bookable";

const focusRing = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

const AVAILABILITY_CLASS: Record<Schemas["ShowtimeAvailability"], string> = {
  AVAILABLE: "border-border text-foreground",
  ALMOST_FULL: "border-warning text-warning",
  SOLD_OUT: "border-border bg-muted text-muted-foreground",
  SALES_CLOSED: "border-border text-muted-foreground",
};

export function ShowtimeList({
  slots,
  language,
  density = "comfortable",
  bookingHref,
  renderLink,
}: {
  slots: Schemas["ShowtimeSlot"][];
  language: CatalogLanguage;
  density?: "comfortable" | "compact";
  bookingHref: (showtimeId: number) => string;
  renderLink: (props: CatalogLinkProps) => ReactNode;
}) {
  const { t } = useTranslation("catalog");
  const groups = groupByRoom(slots);
  return (
    <div className="flex flex-col gap-6">
      {groups.map((group) => (
        <RoomGroup key={group.room.id} roomName={group.room.name}>
          <ul className="flex flex-wrap gap-2">
            {group.slots.map((slot) => {
              const time = formatShowtimeTime(slot.startsAt, language);
              const availability = t(`availability.${slot.availability}`);
              const seats = t("showtimes.seatsLeft", { count: slot.seatsLeft });
              const className = cn(
                "font-label inline-flex min-h-11 min-w-11 flex-col items-start justify-center border px-3 py-2 text-left",
                density === "compact" ? "text-[11px]" : "text-xs",
                AVAILABILITY_CLASS[slot.availability],
                focusRing,
              );
              const body = (
                <>
                  <span>{time}</span>
                  <span>{availability}</span>
                  <span>{seats}</span>
                </>
              );
              return (
                <li key={slot.id}>
                  {isBookable(slot.availability) ? (
                    renderLink({ href: bookingHref(slot.id), className, children: body })
                  ) : (
                    <button type="button" disabled className={className}>
                      {body}
                    </button>
                  )}
                </li>
              );
            })}
          </ul>
        </RoomGroup>
      ))}
    </div>
  );
}

function RoomGroup({ roomName, children }: { roomName: string; children: ReactNode }) {
  const headingId = useId();
  return (
    <section aria-labelledby={headingId}>
      <h3 id={headingId} className="font-label text-muted-foreground mb-2">
        {roomName}
      </h3>
      {children}
    </section>
  );
}

function groupByRoom(slots: Schemas["ShowtimeSlot"][]): Array<{
  room: Schemas["RoomRef"];
  slots: Schemas["ShowtimeSlot"][];
}> {
  const rooms = new Map<number, { room: Schemas["RoomRef"]; slots: Schemas["ShowtimeSlot"][] }>();
  for (const slot of slots) {
    const existing = rooms.get(slot.room.id);
    if (existing) {
      existing.slots.push(slot);
    } else {
      rooms.set(slot.room.id, { room: slot.room, slots: [slot] });
    }
  }
  return [...rooms.values()];
}
