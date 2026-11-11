import { http, HttpResponse, type HttpHandler } from "msw";
import type { Schemas } from "@/lib/api/types";
import {
  addCinemaDays,
  cinemaDateISO,
  cinemaWeekdayIndex,
  daysBetweenCinemaDates,
  formatShowtimeTime,
} from "@/lib/dates";

type Language = "vi" | "en";
type ListStatus = "NOW_SHOWING" | "COMING_SOON";

const GENRES = {
  "sci-fi": { vi: "Khoa học viễn tưởng", en: "Science fiction" },
  drama: { vi: "Chính kịch", en: "Drama" },
  action: { vi: "Hành động", en: "Action" },
  romance: { vi: "Lãng mạn", en: "Romance" },
} as const;

type GenreCode = keyof typeof GENRES;

type Seed = {
  id: number;
  slug: string;
  originalTitle: string;
  status: ListStatus;
  ageRating: Schemas["AgeRating"];
  durationMin: number;
  countryCode: string;
  audioLanguage: string;
  subtitleLanguage: string | null;
  releaseDate: string;
  posterUrl: string;
  backdropUrl: string | null;
  trailerYoutubeId: string | null;
  directors: string[];
  cast: string[];
  genreCodes: GenreCode[];
  copy: Record<Language, { title: string; synopsis: string }>;
};

const ROOMS: Array<Schemas["CinemaRoom"] & { units: number }> = [
  { id: 1, name: "Room 1", singleSeats: 160, coupleSeats: 8, capacityPeople: 176, units: 168 },
  { id: 2, name: "Room 2", singleSeats: 126, coupleSeats: 7, capacityPeople: 140, units: 133 },
  { id: 3, name: "Room 3", singleSeats: 96, coupleSeats: 6, capacityPeople: 108, units: 102 },
  { id: 4, name: "Room 4", singleSeats: 96, coupleSeats: 6, capacityPeople: 108, units: 102 },
  { id: 5, name: "Room 5", singleSeats: 60, coupleSeats: 5, capacityPeople: 70, units: 65 },
];

const CINEMA: Schemas["Cinema"] = {
  name: "CineBot Lumière",
  address: "123 Đường Demo, Quận 1, TP.HCM",
  phone: "028 0000 0000",
  timezone: "Asia/Ho_Chi_Minh",
  openingHours: "08:30 – 24:00",
  mapUrl: "https://maps.example.org/?q=CineBot+Lumiere",
  demoMode: true,
  rooms: ROOMS.map((room) => ({
    id: room.id,
    name: room.name,
    singleSeats: room.singleSeats,
    coupleSeats: room.coupleSeats,
    capacityPeople: room.capacityPeople,
  })),
};

function seeds(now: Date): Seed[] {
  const today = cinemaDateISO(now);
  return [
    {
      id: 4,
      slug: "quiet-orbit",
      originalTitle: "Quiet Orbit",
      status: "NOW_SHOWING",
      ageRating: "P",
      durationMin: 105,
      countryCode: "FR",
      audioLanguage: "fr",
      subtitleLanguage: "en",
      releaseDate: addCinemaDays(today, -1),
      posterUrl: "https://picsum.photos/seed/cinebot-orbit/600/900",
      backdropUrl: "https://picsum.photos/seed/cinebot-orbit-wide/1600/900",
      trailerYoutubeId: "ysz5S6PUM-U",
      directors: ["Camille Laurent"],
      cast: ["Inès Morel", "Jonah Adeyemi"],
      genreCodes: ["action", "sci-fi"],
      copy: {
        vi: {
          title: "Quỹ Đạo Lặng",
          synopsis: "Một phi hành gia trẻ tìm đường về nhà qua quỹ đạo im ắng quanh Trái Đất.",
        },
        en: {
          title: "Quiet Orbit",
          synopsis: "A young astronaut looks for a way home through the silent orbit around Earth.",
        },
      },
    },
    {
      id: 2,
      slug: "paper-lanterns",
      originalTitle: "Paper Lanterns",
      status: "NOW_SHOWING",
      ageRating: "T16",
      durationMin: 118,
      countryCode: "VN",
      audioLanguage: "vi",
      subtitleLanguage: null,
      releaseDate: addCinemaDays(today, -3),
      posterUrl: "https://picsum.photos/seed/cinebot-lantern/600/900",
      backdropUrl: "https://picsum.photos/seed/cinebot-lantern-wide/1600/900",
      trailerYoutubeId: "M7lc1UVf-VE",
      directors: ["Lan Phạm"],
      cast: ["Mai Trần", "Hải Đỗ"],
      genreCodes: ["romance"],
      copy: {
        vi: {
          title: "Đèn Giấy",
          synopsis: "Hai người thả đèn trên sông và hẹn gặp lại vào cuối mùa mưa.",
        },
        en: {
          title: "Paper Lanterns",
          synopsis: "Two people set lanterns on the river and promise to meet again when the rains end.",
        },
      },
    },
    {
      id: 3,
      slug: "north-station",
      originalTitle: "North Station",
      status: "NOW_SHOWING",
      ageRating: "K",
      durationMin: 129,
      countryCode: "KR",
      audioLanguage: "ko",
      subtitleLanguage: "vi",
      releaseDate: addCinemaDays(today, -12),
      posterUrl: "https://picsum.photos/seed/cinebot-station/600/900",
      backdropUrl: "https://picsum.photos/seed/cinebot-station-wide/1600/900",
      trailerYoutubeId: null,
      directors: ["Seo Min-jae"],
      cast: ["Park Hae-rin", "Choi Eun"],
      genreCodes: ["drama"],
      copy: {
        vi: {
          title: "Ga Phía Bắc",
          synopsis: "Một đêm muộn ở ga cuối, người soát vé nhận ra hành khách mình đã chờ mười năm.",
        },
        en: {
          title: "North Station",
          synopsis: "On a late night at the last station, a conductor recognises the passenger they waited ten years for.",
        },
      },
    },
    {
      id: 1,
      slug: "dune-part-two",
      originalTitle: "Dune: Part Two",
      status: "NOW_SHOWING",
      ageRating: "T13",
      durationMin: 166,
      countryCode: "US",
      audioLanguage: "en",
      subtitleLanguage: "vi",
      releaseDate: "2026-10-30",
      posterUrl: "https://cdn.example.org/posters/dune2.jpg",
      backdropUrl: "https://cdn.example.org/backdrops/dune2.jpg",
      trailerYoutubeId: "Way9Dexny3w",
      directors: ["Denis Villeneuve"],
      cast: ["Timothée Chalamet", "Zendaya", "Rebecca Ferguson"],
      genreCodes: ["sci-fi"],
      copy: {
        vi: {
          title: "Dune: Hành Tinh Cát – Phần Hai",
          synopsis: "Paul Atreides hợp lực cùng Chani và người Fremen…",
        },
        en: {
          title: "Dune: Part Two",
          synopsis: "Paul Atreides unites with Chani and the Fremen.",
        },
      },
    },
    {
      id: 5,
      slug: "horizon-west",
      originalTitle: "Western Horizon",
      status: "COMING_SOON",
      ageRating: "T13",
      durationMin: 142,
      countryCode: "US",
      audioLanguage: "en",
      subtitleLanguage: "vi",
      releaseDate: addCinemaDays(today, 18),
      posterUrl: "https://picsum.photos/seed/cinebot-horizon/600/900",
      backdropUrl: "https://picsum.photos/seed/cinebot-horizon-wide/1600/900",
      trailerYoutubeId: "aqz-KE-bpKQ",
      directors: ["Elena Vargas"],
      cast: ["Noah Ellis", "Priya Shah"],
      genreCodes: ["action"],
      copy: {
        vi: {
          title: "Chân Trời Tây",
          synopsis: "Một đoàn xe băng qua sa mạc để kịp chuyến tàu cuối cùng trước mùa bão.",
        },
        en: {
          title: "Western Horizon",
          synopsis: "A convoy crosses the desert to catch the last train before storm season.",
        },
      },
    },
    {
      id: 6,
      slug: "monsoon-letter",
      originalTitle: "Monsoon Letter",
      status: "COMING_SOON",
      ageRating: "T18",
      durationMin: 98,
      countryCode: "VN",
      audioLanguage: "vi",
      subtitleLanguage: null,
      releaseDate: addCinemaDays(today, 40),
      posterUrl: "https://picsum.photos/seed/cinebot-monsoon/600/900",
      backdropUrl: null,
      trailerYoutubeId: null,
      directors: ["Khôi Vũ"],
      cast: ["An Lê"],
      genreCodes: ["drama"],
      copy: {
        vi: {
          title: "Thư Mùa Mưa",
          synopsis: "Bức thư không người nhận làm một thị trấn nhỏ phải nhìn lại một bí mật cũ.",
        },
        en: {
          title: "Monsoon Letter",
          synopsis: "An unaddressed letter forces a small town to look again at an old secret.",
        },
      },
    },
  ];
}

function languageOf(request: Request): Language {
  const header = request.headers.get("accept-language") ?? "vi";
  return header.toLowerCase().startsWith("en") ? "en" : "vi";
}

function toSummary(movie: Seed, language: Language): Schemas["MovieSummary"] {
  const copy = movie.copy[language];
  return {
    id: movie.id,
    slug: movie.slug,
    title: copy.title,
    originalTitle: movie.originalTitle,
    status: movie.status,
    ageRating: movie.ageRating,
    durationMin: movie.durationMin,
    genres: movie.genreCodes.map((code) => ({ code, name: GENRES[code][language] })),
    countryCode: movie.countryCode,
    audioLanguage: movie.audioLanguage,
    subtitleLanguage: movie.subtitleLanguage,
    releaseDate: movie.releaseDate,
    posterUrl: movie.posterUrl,
    backdropUrl: movie.backdropUrl,
    trailerYoutubeId: movie.trailerYoutubeId,
    synopsis: copy.synopsis,
    directors: movie.directors,
  };
}

export function listMoviesPayload(language: Language, status: ListStatus, genre?: string | null, now = new Date()): Schemas["MovieSummary"][] {
  return seeds(now)
    .filter((movie) => movie.status === status)
    .filter((movie) => !genre || movie.genreCodes.some((code) => code === genre))
    .sort((left, right) => {
      const order = left.releaseDate.localeCompare(right.releaseDate);
      return status === "COMING_SOON" ? order : -order;
    })
    .map((movie) => toSummary(movie, language));
}

function problem(status: number, code: "NOT_FOUND" | "VALIDATION_FAILED") {
  const body: Schemas["Problem"] = {
    type: "about:blank",
    title: status === 404 ? "Not Found" : "Bad Request",
    status,
    code,
  };
  return HttpResponse.json(body, { status });
}

function dayTypeFor(isoDate: string): Schemas["DayType"] {
  const weekday = cinemaWeekdayIndex(isoDate);
  if (weekday === 1) {
    return "DISCOUNT_DAY";
  }
  if (weekday === 5 || weekday === 6) {
    return "WEEKEND";
  }
  return "WEEKDAY";
}

type SlotPlan = {
  time: string;
  roomId: number;
  availability: Schemas["ShowtimeAvailability"];
  seatsLeft: number;
};

function plansForOffset(offset: number): SlotPlan[] {
  if (offset < 0 || offset === 6) {
    return [];
  }
  if (offset === 1) {
    return [
      { time: "14:10", roomId: 5, availability: "AVAILABLE", seatsLeft: 40 },
      { time: "18:00", roomId: 1, availability: "AVAILABLE", seatsLeft: 120 },
      { time: "18:40", roomId: 2, availability: "ALMOST_FULL", seatsLeft: 8 },
      { time: "19:20", roomId: 3, availability: "SOLD_OUT", seatsLeft: 0 },
      { time: "20:00", roomId: 4, availability: "SALES_CLOSED", seatsLeft: 40 },
    ];
  }
  if (offset === 2) {
    return [{ time: "15:20", roomId: 1, availability: "AVAILABLE", seatsLeft: 90 }];
  }
  return [
    { time: "11:00", roomId: 1, availability: "AVAILABLE", seatsLeft: 100 },
    { time: "16:30", roomId: 2, availability: "AVAILABLE", seatsLeft: 70 },
  ];
}

function plusMinutes(start: string, minutes: number): string {
  const next = new Date(Date.parse(start) + minutes * 60_000);
  return `${cinemaDateISO(next)}T${formatShowtimeTime(next.toISOString(), "vi")}:00+07:00`;
}

function showtimesFor(movie: Seed, date: string, today: string): Schemas["ShowtimeSlot"][] {
  if (movie.status !== "NOW_SHOWING") {
    return [];
  }
  const offset = daysBetweenCinemaDates(today, date);
  const plans = plansForOffset(offset);
  const slots: Schemas["ShowtimeSlot"][] = [];
  plans.forEach((plan, index) => {
    const room = ROOMS.find((item) => item.id === plan.roomId);
    if (!room) {
      return;
    }
    const startsAt = `${date}T${plan.time}:00+07:00`;
    if (Date.parse(startsAt) <= Date.now()) {
      return;
    }
    slots.push({
      id: movie.id * 1_000_000 + offset * 1_000 + index,
      startsAt,
      endsAt: plusMinutes(startsAt, movie.durationMin),
      room: { id: room.id, name: room.name },
      dayType: dayTypeFor(date),
      seatsLeft: plan.seatsLeft,
      totalSeats: room.units,
      availability: plan.availability,
    });
  });
  return slots;
}

function readDays(value: string | null): number | null {
  if (value === null || value === "") {
    return 7;
  }
  if (!/^\d+$/.test(value)) {
    return null;
  }
  const days = Number(value);
  if (days < 1 || days > 7) {
    return null;
  }
  return days;
}

function readFrom(value: string | null, today: string): string | null {
  if (value === null || value === "") {
    return today;
  }
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return null;
  }
  const [year, month, day] = value.split("-").map(Number);
  if (year === undefined || month === undefined || day === undefined) {
    return null;
  }
  const check = new Date(Date.UTC(year, month - 1, day));
  if (check.getUTCFullYear() !== year || check.getUTCMonth() !== month - 1 || check.getUTCDate() !== day) {
    return null;
  }
  const last = addCinemaDays(today, 6);
  if (value < today || value > last) {
    return null;
  }
  return value;
}

export const catalogHandlers: HttpHandler[] = [
  http.get("/api/movies", ({ request }) => {
    const url = new URL(request.url);
    const statusParam = url.searchParams.get("status");
    if (statusParam && statusParam !== "NOW_SHOWING" && statusParam !== "COMING_SOON") {
      return problem(400, "VALIDATION_FAILED");
    }
    const status: ListStatus = statusParam === "COMING_SOON" ? "COMING_SOON" : "NOW_SHOWING";
    return HttpResponse.json(listMoviesPayload(languageOf(request), status, url.searchParams.get("genre")));
  }),
  http.get("/api/movies/:slug/showtimes", ({ request, params }) => {
    const slug = String(params.slug ?? "");
    const movie = seeds(new Date()).find((item) => item.slug === slug);
    if (!movie) {
      return problem(404, "NOT_FOUND");
    }
    const url = new URL(request.url);
    const today = cinemaDateISO();
    const from = readFrom(url.searchParams.get("from"), today);
    const days = readDays(url.searchParams.get("days"));
    if (!from || days === null) {
      return problem(400, "VALIDATION_FAILED");
    }
    const body: Schemas["MovieShowtimes"] = {
      movieSlug: movie.slug,
      from,
      days: Array.from({ length: days }, (_, index) => {
        const date = addCinemaDays(from, index);
        return { date, showtimes: showtimesFor(movie, date, today) };
      }),
    };
    return HttpResponse.json(body);
  }),
  http.get("/api/movies/:slug", ({ request, params }) => {
    const slug = String(params.slug ?? "");
    const movie = seeds(new Date()).find((item) => item.slug === slug);
    if (!movie) {
      return problem(404, "NOT_FOUND");
    }
    const detail: Schemas["MovieDetail"] = { ...toSummary(movie, languageOf(request)), cast: movie.cast };
    return HttpResponse.json(detail);
  }),
  http.get("/api/cinema", () => HttpResponse.json(CINEMA)),
];
