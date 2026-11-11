import type { Schemas } from "@/lib/api/types";

export function isBookable(availability: Schemas["ShowtimeAvailability"]): boolean {
  return availability === "AVAILABLE" || availability === "ALMOST_FULL";
}
