import type { Schemas } from "@/lib/api/types";

export const MAX_SEAT_UNITS = 8;

export type TicketQuantities = Schemas["TicketQuantities"];
export type SeatChoice = {
  seatType: Schemas["SeatType"];
};

export interface SelectionAssessment {
  unitCount: number;
  people: number;
  withinLimit: boolean;
  countsMatch: boolean;
  singleSeats: number;
  coupleSeats: number;
}

export interface AssignedSeat {
  label: string;
  ticketType: Schemas["TicketType"];
}

export function ticketUnitCount(quantities: TicketQuantities): number {
  return quantities.adult + quantities.student + quantities.couple;
}

export function ticketPeople(quantities: TicketQuantities): number {
  return quantities.adult + quantities.student + quantities.couple * 2;
}

export function isTicketCountAllowed(quantities: TicketQuantities): boolean {
  const units = ticketUnitCount(quantities);
  return units >= 1 && units <= MAX_SEAT_UNITS;
}

export function assessSelection(
  seats: readonly SeatChoice[],
  quantities: TicketQuantities,
): SelectionAssessment {
  let singleSeats = 0;
  let coupleSeats = 0;
  for (const seat of seats) {
    if (seat.seatType === "COUPLE") {
      coupleSeats += 1;
    } else {
      singleSeats += 1;
    }
  }
  const unitCount = singleSeats + coupleSeats;
  return {
    unitCount,
    people: singleSeats + coupleSeats * 2,
    withinLimit: unitCount >= 1 && unitCount <= MAX_SEAT_UNITS,
    countsMatch:
      singleSeats === quantities.adult + quantities.student && coupleSeats === quantities.couple,
    singleSeats,
    coupleSeats,
  };
}

function seatOrder(label: string): { row: string; number: number } {
  const match = /^([A-Za-z]+)(\d+)$/.exec(label);
  const row = match?.[1];
  const number = match?.[2];
  if (row === undefined || number === undefined) {
    return { row: label, number: Number.MAX_SAFE_INTEGER };
  }
  return { row, number: Number(number) };
}

export function assignTicketTypes(
  seats: readonly { label: string; seatType: Schemas["SeatType"] }[],
  quantities: TicketQuantities,
): AssignedSeat[] {
  const sorted = [...seats].sort((left, right) => {
    const leftKey = seatOrder(left.label);
    const rightKey = seatOrder(right.label);
    const byRow = leftKey.row.localeCompare(rightKey.row, "en");
    if (byRow !== 0) {
      return byRow;
    }
    return leftKey.number - rightKey.number;
  });

  const assigned: AssignedSeat[] = [];
  let studentsLeft = quantities.student;
  for (const seat of sorted) {
    if (seat.seatType === "COUPLE") {
      assigned.push({ label: seat.label, ticketType: "COUPLE" });
      continue;
    }
    if (studentsLeft > 0) {
      studentsLeft -= 1;
      assigned.push({ label: seat.label, ticketType: "STUDENT" });
      continue;
    }
    assigned.push({ label: seat.label, ticketType: "ADULT" });
  }
  return assigned;
}
