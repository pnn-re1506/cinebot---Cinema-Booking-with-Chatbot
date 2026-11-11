import { describe, expect, it } from "vitest";
import {
  addCinemaDays,
  cinemaDateISO,
  formatDateStripLabel,
  formatDayMonth,
  formatDuration,
  formatFullDate,
  formatShowtimeTime,
} from "./dates";

const BEFORE_MIDNIGHT = new Date("2026-11-11T16:30:00.000Z");
const AT_MIDNIGHT = new Date("2026-11-11T17:00:00.000Z");
const AFTER_MIDNIGHT = new Date("2026-11-11T17:30:00.000Z");

describe("cinema dates", () => {
  it("keeps the cinema calendar date across midnight in Asia/Ho_Chi_Minh", () => {
    expect(cinemaDateISO(BEFORE_MIDNIGHT)).toBe("2026-11-11");
    expect(cinemaDateISO(AT_MIDNIGHT)).toBe("2026-11-12");
    expect(cinemaDateISO(AFTER_MIDNIGHT)).toBe("2026-11-12");
    expect(addCinemaDays("2026-11-30", 1)).toBe("2026-12-01");
    expect(addCinemaDays("2026-12-31", 1)).toBe("2027-01-01");
  });

  it.each(["vi", "en"] as const)("formats showtime clocks in 24-hour time for %s", (language) => {
    expect(formatShowtimeTime("2026-11-11T12:30:00.000Z", language)).toBe("19:30");
    expect(formatShowtimeTime(BEFORE_MIDNIGHT.toISOString(), language)).toBe("23:30");
    expect(formatShowtimeTime(AT_MIDNIGHT.toISOString(), language)).toBe("00:00");
    expect(formatShowtimeTime(AFTER_MIDNIGHT.toISOString(), language)).toBe("00:30");
  });

  it("labels the date strip in Vietnamese and English, including today", () => {
    expect(formatDateStripLabel("2026-11-11", "vi", BEFORE_MIDNIGHT)).toBe("Hôm nay");
    expect(formatDateStripLabel("2026-11-12", "vi", BEFORE_MIDNIGHT)).toBe("T5 12/11");
    expect(formatDateStripLabel("2026-11-12", "vi", AT_MIDNIGHT)).toBe("Hôm nay");
    expect(formatDateStripLabel("2026-11-11", "en", BEFORE_MIDNIGHT)).toBe("Today");
    expect(formatDateStripLabel("2026-11-12", "en", BEFORE_MIDNIGHT)).toBe("Thu 12 Nov");
    expect(formatDateStripLabel("2026-11-12", "en", AFTER_MIDNIGHT)).toBe("Today");
  });

  it("formats release dates and durations in both languages", () => {
    expect(formatFullDate("2026-11-12", "vi")).toBe("Thứ Năm, 12/11/2026");
    expect(formatFullDate("2026-11-12", "en")).toBe("Thursday, 12 Nov 2026");
    expect(formatDayMonth("2026-11-28", "vi")).toBe("28/11");
    expect(formatDayMonth("2026-11-28", "en")).toBe("28 Nov");
    expect(formatDuration(162, "vi")).toBe("2 giờ 42 phút");
    expect(formatDuration(162, "en")).toBe("2h 42m");
    expect(formatDuration(45, "vi")).toBe("45 phút");
    expect(formatDuration(120, "en")).toBe("2h");
  });
});
