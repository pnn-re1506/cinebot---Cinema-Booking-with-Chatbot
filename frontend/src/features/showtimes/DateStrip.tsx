import { useTranslation } from "react-i18next";
import { cn } from "@/components/ui/utils";

export type DateStripDay = {
  date: string;
  label: string;
  disabled: boolean;
};

const focusRing = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function DateStrip({
  days,
  selectedDate,
  onSelect,
  density = "comfortable",
}: {
  days: DateStripDay[];
  selectedDate: string | null;
  onSelect: (date: string) => void;
  density?: "comfortable" | "compact";
}) {
  const { t } = useTranslation("catalog");
  return (
    <div role="group" aria-label={t("showtimes.dates")} className="flex gap-2 overflow-x-auto pb-1">
      {days.map((day) => {
        const selected = day.date === selectedDate;
        return (
          <button
            key={day.date}
            type="button"
            disabled={day.disabled}
            aria-pressed={selected}
            onClick={() => onSelect(day.date)}
            className={cn(
              "font-label min-h-11 shrink-0 border px-4",
              density === "compact" ? "text-xs" : "text-sm",
              selected ? "border-primary bg-primary text-primary-foreground" : "border-border text-muted-foreground",
              "disabled:cursor-not-allowed disabled:opacity-40",
              focusRing,
            )}
          >
            {day.label}
          </button>
        );
      })}
    </div>
  );
}
