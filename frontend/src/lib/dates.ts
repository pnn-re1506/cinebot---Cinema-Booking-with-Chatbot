export const CINEMA_TIME_ZONE = "Asia/Ho_Chi_Minh";

export type CatalogLanguage = "vi" | "en";

const WEEKDAY_INDEX: Record<string, number> = {
  Mon: 0,
  Tue: 1,
  Wed: 2,
  Thu: 3,
  Fri: 4,
  Sat: 5,
  Sun: 6,
};

const VI_WEEKDAY_SHORT = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"] as const;
const EN_WEEKDAY_SHORT = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"] as const;
const VI_WEEKDAY_LONG = ["Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật"] as const;
const EN_WEEKDAY_LONG = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"] as const;
const EN_MONTH_SHORT = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"] as const;

type ZonedParts = {
  year: number;
  month: number;
  day: number;
  hour: number;
  minute: number;
  weekday: number;
};

export function catalogLanguage(language: string | undefined): CatalogLanguage {
  return language?.toLowerCase().startsWith("en") ? "en" : "vi";
}

function pad(value: number): string {
  return String(value).padStart(2, "0");
}

function at<T>(items: readonly T[], index: number): T {
  const value = items[index];
  if (value === undefined) {
    throw new Error(`Missing formatted part at index ${index}`);
  }
  return value;
}

function zonedParts(instant: Date): ZonedParts {
  const formatter = new Intl.DateTimeFormat("en-US", {
    timeZone: CINEMA_TIME_ZONE,
    weekday: "short",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
  });
  const mapped: Partial<Record<Intl.DateTimeFormatPartTypes, string>> = {};
  for (const part of formatter.formatToParts(instant)) {
    if (part.type !== "literal") {
      mapped[part.type] = part.value;
    }
  }
  const weekdayToken = (mapped.weekday ?? "").replace(".", "");
  const weekday = WEEKDAY_INDEX[weekdayToken];
  if (weekday === undefined || mapped.year === undefined || mapped.month === undefined || mapped.day === undefined) {
    throw new Error("Could not read the cinema calendar");
  }
  let hour = Number(mapped.hour ?? "0");
  if (hour === 24) {
    hour = 0;
  }
  return {
    year: Number(mapped.year),
    month: Number(mapped.month),
    day: Number(mapped.day),
    hour,
    minute: Number(mapped.minute ?? "0"),
    weekday,
  };
}

export function cinemaDateISO(instant: Date = new Date()): string {
  const parts = zonedParts(instant);
  return `${parts.year}-${pad(parts.month)}-${pad(parts.day)}`;
}

export function addCinemaDays(isoDate: string, days: number): string {
  const [year, month, day] = isoDate.split("-").map(Number);
  if (year === undefined || month === undefined || day === undefined || Number.isNaN(year)) {
    throw new Error(`Invalid cinema date: ${isoDate}`);
  }
  const utc = new Date(Date.UTC(year, month - 1, day + days));
  return `${utc.getUTCFullYear()}-${pad(utc.getUTCMonth() + 1)}-${pad(utc.getUTCDate())}`;
}

export function cinemaWeekdayIndex(isoDate: string): number {
  return zonedParts(new Date(`${isoDate}T12:00:00+07:00`)).weekday;
}

export function daysBetweenCinemaDates(from: string, to: string): number {
  const start = Date.parse(`${from}T00:00:00Z`);
  const end = Date.parse(`${to}T00:00:00Z`);
  return Math.round((end - start) / 86_400_000);
}

/** 24-hour clock in Asia/Ho_Chi_Minh. Vietnamese and English use the same clock face. */
export function formatShowtimeTime(isoInstant: string, language: CatalogLanguage): string {
  const locale = language === "en" ? "en-GB" : "vi-VN";
  const parts = new Intl.DateTimeFormat(locale, {
    timeZone: CINEMA_TIME_ZONE,
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
  }).formatToParts(new Date(isoInstant));
  const hourPart = parts.find((part) => part.type === "hour")?.value ?? "00";
  const minutePart = parts.find((part) => part.type === "minute")?.value ?? "00";
  const hour = hourPart === "24" ? "00" : hourPart.padStart(2, "0");
  return `${hour}:${minutePart.padStart(2, "0")}`;
}

export function formatDateStripLabel(isoDate: string, language: CatalogLanguage, now: Date = new Date()): string {
  if (isoDate === cinemaDateISO(now)) {
    return language === "vi" ? "Hôm nay" : "Today";
  }
  const parts = zonedParts(new Date(`${isoDate}T12:00:00+07:00`));
  if (language === "vi") {
    return `${at(VI_WEEKDAY_SHORT, parts.weekday)} ${parts.day}/${parts.month}`;
  }
  return `${at(EN_WEEKDAY_SHORT, parts.weekday)} ${parts.day} ${at(EN_MONTH_SHORT, parts.month - 1)}`;
}

export function formatFullDate(isoDate: string, language: CatalogLanguage): string {
  const parts = zonedParts(new Date(`${isoDate}T12:00:00+07:00`));
  if (language === "vi") {
    return `${at(VI_WEEKDAY_LONG, parts.weekday)}, ${parts.day}/${parts.month}/${parts.year}`;
  }
  return `${at(EN_WEEKDAY_LONG, parts.weekday)}, ${parts.day} ${at(EN_MONTH_SHORT, parts.month - 1)} ${parts.year}`;
}

export function formatDayMonth(isoDate: string, language: CatalogLanguage): string {
  const parts = zonedParts(new Date(`${isoDate}T12:00:00+07:00`));
  if (language === "vi") {
    return `${parts.day}/${parts.month}`;
  }
  return `${parts.day} ${at(EN_MONTH_SHORT, parts.month - 1)}`;
}

export function formatDuration(totalMinutes: number, language: CatalogLanguage): string {
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  if (language === "vi") {
    if (hours <= 0) {
      return `${minutes} phút`;
    }
    if (minutes === 0) {
      return `${hours} giờ`;
    }
    return `${hours} giờ ${minutes} phút`;
  }
  if (hours <= 0) {
    return `${minutes}m`;
  }
  if (minutes === 0) {
    return `${hours}h`;
  }
  return `${hours}h ${minutes}m`;
}
