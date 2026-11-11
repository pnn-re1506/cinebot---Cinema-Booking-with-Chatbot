import { describe, expect, it } from "vitest";
import fixture from "../../../../../shared/fixtures/pricing-cases.json";
import {
  MAX_SEAT_UNITS,
  assessSelection,
  assignTicketTypes,
  isTicketCountAllowed,
  ticketPeople,
  ticketUnitCount,
} from "./selection";

function seatType(value: string): "SINGLE" | "COUPLE" {
  if (value === "SINGLE" || value === "COUPLE") {
    return value;
  }
  throw new Error(`Unexpected seat type: ${value}`);
}

describe("seat units and ticket counts", () => {
  it("counts a couple seat as one unit and two people", () => {
    const assessment = assessSelection(
      [{ seatType: "SINGLE" }, { seatType: "SINGLE" }, { seatType: "COUPLE" }],
      { adult: 2, student: 0, couple: 1 },
    );

    expect(assessment).toEqual({
      unitCount: 3,
      people: 4,
      withinLimit: true,
      countsMatch: true,
      singleSeats: 2,
      coupleSeats: 1,
    });
    expect(ticketPeople({ adult: 1, student: 1, couple: 1 })).toBe(4);
  });

  it("allows 1 to 8 seat units and rejects an empty or oversized booking", () => {
    expect(MAX_SEAT_UNITS).toBe(8);

    const eight = Array.from({ length: 8 }, () => ({ seatType: "SINGLE" as const }));
    const nine = Array.from({ length: 9 }, () => ({ seatType: "SINGLE" as const }));

    expect(assessSelection(eight, { adult: 8, student: 0, couple: 0 }).withinLimit).toBe(true);
    expect(assessSelection([], { adult: 0, student: 0, couple: 0 })).toMatchObject({
      unitCount: 0,
      withinLimit: false,
      countsMatch: true,
    });
    expect(assessSelection(nine, { adult: 9, student: 0, couple: 0 }).withinLimit).toBe(false);
    expect(isTicketCountAllowed({ adult: 0, student: 0, couple: 0 })).toBe(false);
    expect(isTicketCountAllowed({ adult: 1, student: 0, couple: 0 })).toBe(true);
    expect(ticketUnitCount({ adult: 6, student: 0, couple: 2 })).toBe(8);
    expect(isTicketCountAllowed({ adult: 6, student: 0, couple: 2 })).toBe(true);
    expect(isTicketCountAllowed({ adult: 7, student: 0, couple: 2 })).toBe(false);
  });

  it("requires single seats to equal adult plus student and couple seats to equal the couple quantity", () => {
    expect(
      assessSelection([{ seatType: "SINGLE" }, { seatType: "SINGLE" }], {
        adult: 1,
        student: 0,
        couple: 0,
      }).countsMatch,
    ).toBe(false);
    expect(
      assessSelection([{ seatType: "COUPLE" }], { adult: 0, student: 0, couple: 0 }).countsMatch,
    ).toBe(false);
    expect(
      assessSelection([{ seatType: "SINGLE" }, { seatType: "COUPLE" }], {
        adult: 0,
        student: 1,
        couple: 1,
      }).countsMatch,
    ).toBe(true);
  });
});

describe("assignTicketTypes", () => {
  for (const testCase of fixture.ticketAssignmentCases) {
    it(`${testCase.id}: ${testCase.description}`, () => {
      expect(
        assignTicketTypes(
          testCase.seats.map((seat) => ({
            label: seat.label,
            seatType: seatType(seat.seatType),
          })),
          testCase.quantities,
        ),
      ).toEqual(testCase.expected);
    });
  }

  it("does not spend a student ticket on a couple seat that sorts first", () => {
    expect(
      assignTicketTypes(
        [
          { label: "K1", seatType: "COUPLE" },
          { label: "A2", seatType: "SINGLE" },
        ],
        { adult: 0, student: 1, couple: 1 },
      ),
    ).toEqual([
      { label: "A2", ticketType: "STUDENT" },
      { label: "K1", ticketType: "COUPLE" },
    ]);
  });
});
