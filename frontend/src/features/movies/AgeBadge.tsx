import { useTranslation } from "react-i18next";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import type { Schemas } from "@/lib/api/types";
import { cn } from "@/components/ui/utils";

const AGE_CLASS: Record<Schemas["AgeRating"], string> = {
  P: "bg-age-p text-background",
  K: "bg-age-k text-background",
  T13: "bg-age-t13 text-background",
  T16: "bg-age-t16 text-background",
  T18: "bg-age-t18 text-background",
};

const focusRing = "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring";

export function AgeBadge({
  rating,
  interactive = true,
}: {
  rating: Schemas["AgeRating"];
  interactive?: boolean;
}) {
  const { t } = useTranslation("catalog");
  const explanation = t(`age.${rating}`);
  const className = cn("font-label inline-flex items-center justify-center px-1.5 py-0.5", AGE_CLASS[rating]);

  if (!interactive) {
    return <span className={className}>{rating}</span>;
  }

  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <button type="button" className={cn(className, "min-h-11 min-w-11", focusRing)} aria-label={`${rating}. ${explanation}`}>
          {rating}
        </button>
      </TooltipTrigger>
      <TooltipContent>{explanation}</TooltipContent>
    </Tooltip>
  );
}
