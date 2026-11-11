import { describe, expect, it } from "vitest";
import fixture from "../../../shared/fixtures/pricing-cases.json";
import { discountedSnackUnitPrice, displayBookingTotals, formatVnd } from "./money";

describe("formatVnd", () => {
  it("formats 79000 in Vietnamese and English with the shared VND grouping", () => {
    expect(formatVnd(79_000, "vi")).toBe("79.000 ₫");
    expect(formatVnd(79_000, "en")).toBe("79.000 ₫");
  });

  it("formats the design-system examples as integer dong", () => {
    expect(formatVnd(55_000, "vi")).toBe("55.000 ₫");
    expect(formatVnd(55_000, "en")).toBe("55.000 ₫");
    expect(formatVnd(129_000, "vi")).toBe("129.000 ₫");
    expect(formatVnd(1_000_000, "en")).toBe("1.000.000 ₫");
    expect(formatVnd(0, "vi")).toBe("0 ₫");
    expect(formatVnd(-55_000, "en")).toBe("-55.000 ₫");
  });

  it("never shows a fractional dong", () => {
    expect(formatVnd(79_000.9, "vi")).toBe("79.000 ₫");
  });
});

describe("discountedSnackUnitPrice", () => {
  for (const testCase of fixture.snackDiscountCases) {
    it(`${testCase.id}: ${testCase.unitPrice} at ${testCase.pct}%`, () => {
      expect(discountedSnackUnitPrice(testCase.unitPrice, testCase.pct)).toBe(testCase.expected);
    });
  }
});

describe("displayBookingTotals", () => {
  for (const testCase of fixture.bookingCases) {
    it(`${testCase.id}: ${testCase.description}`, () => {
      const discountPct = testCase.isVip ? fixture.defaultPolicy.vipSnackDiscountPct : 0;
      expect(
        displayBookingTotals(testCase.expected.ticketSubtotal, testCase.snacks, discountPct),
      ).toEqual({
        snackLines: testCase.expected.snackLines,
        snackSubtotal: testCase.expected.snackSubtotal,
        snackDiscount: testCase.expected.snackDiscount,
        total: testCase.expected.total,
      });
    });
  }
});
