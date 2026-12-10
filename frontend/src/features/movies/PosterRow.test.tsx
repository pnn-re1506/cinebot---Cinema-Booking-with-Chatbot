import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";
import i18n from "@/i18n";
import { formatDayMonth } from "@/lib/dates";
import type { Schemas } from "@/lib/api/types";
import { PosterRow } from "./PosterRow";
import { installPointerPolyfills } from "./renderCatalog";

const harness = vi.hoisted(() => {
  const state = {
    canScrollPrev: false,
    canScrollNext: true,
    options: undefined as
      | {
          slidesToScroll?: unknown;
          duration?: unknown;
          watchDrag?: unknown;
          axis?: unknown;
          align?: unknown;
          loop?: unknown;
        }
      | undefined,
    scrollPrev: vi.fn(),
    scrollNext: vi.fn(),
  };
  const api = {
    canScrollPrev: () => state.canScrollPrev,
    canScrollNext: () => state.canScrollNext,
    scrollPrev: state.scrollPrev,
    scrollNext: state.scrollNext,
    on: vi.fn(),
    off: vi.fn(),
  };
  return { state, api, ref: vi.fn() };
});

vi.mock("embla-carousel-react", () => ({
  default: (options: unknown) => {
    harness.state.options = options as typeof harness.state.options;
    return [harness.ref, harness.api];
  },
}));

function summary(
  id: number,
  title: string,
  status: Schemas["MovieStatus"] = "NOW_SHOWING",
): Schemas["MovieSummary"] {
  return {
    id,
    slug: `movie-${id}`,
    title,
    originalTitle: title,
    status,
    ageRating: "T13",
    durationMin: 100,
    genres: [{ code: "drama", name: "Chính kịch" }],
    countryCode: "VN",
    audioLanguage: "vi",
    subtitleLanguage: null,
    releaseDate: "2026-11-28",
    posterUrl: `https://cdn.example.org/posters/${id}.jpg`,
    backdropUrl: null,
    trailerYoutubeId: null,
    synopsis: "Tóm tắt",
    directors: ["Lan Phạm"],
  };
}

const posters = [summary(1, "Đèn Giấy"), summary(2, "Ga Phía Bắc"), summary(3, "Quỹ Đạo Lặng")];

function renderRow(movies: Schemas["MovieSummary"][]) {
  installPointerPolyfills();
  return render(
    <MemoryRouter>
      <PosterRow movies={movies} />
    </MemoryRouter>,
  );
}

function mockMotion(matches: boolean) {
  window.matchMedia = ((query: string) => ({
    matches,
    media: query,
    onchange: null,
    addEventListener: () => undefined,
    removeEventListener: () => undefined,
    dispatchEvent: () => false,
    addListener: () => undefined,
    removeListener: () => undefined,
  })) as typeof window.matchMedia;
}

describe("PosterRow", () => {
  beforeEach(() => {
    harness.state.canScrollPrev = false;
    harness.state.canScrollNext = true;
    harness.state.options = undefined;
    harness.state.scrollPrev.mockClear();
    harness.state.scrollNext.mockClear();
    mockMotion(false);
  });

  it("disables the previous control at the start and scrolls a page forward", async () => {
    const user = userEvent.setup();
    renderRow(posters);

    expect(screen.getByRole("heading", { name: "Đèn Giấy" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Trang áp phích trước" })).toBeDisabled();
    const next = screen.getByRole("button", { name: "Trang áp phích sau" });
    expect(next).toBeEnabled();
    await user.click(next);
    expect(harness.state.scrollNext).toHaveBeenCalledTimes(1);
    expect(harness.state.options).toMatchObject({
      align: "start",
      loop: false,
      slidesToScroll: "auto",
      watchDrag: true,
      axis: "x",
      duration: 25,
    });
  });

  it("disables the next control at the end", async () => {
    const user = userEvent.setup();
    harness.state.canScrollPrev = true;
    harness.state.canScrollNext = false;
    renderRow(posters);

    expect(screen.getByRole("button", { name: "Trang áp phích sau" })).toBeDisabled();
    const previous = screen.getByRole("button", { name: "Trang áp phích trước" });
    expect(previous).toBeEnabled();
    await user.click(previous);
    expect(harness.state.scrollPrev).toHaveBeenCalledTimes(1);
    expect(harness.state.scrollNext).not.toHaveBeenCalled();
  });

  it("turns scroll animation off when reduced motion is requested", () => {
    mockMotion(true);
    renderRow(posters);
    expect(harness.state.options).toMatchObject({
      duration: 0,
      slidesToScroll: "auto",
      watchDrag: true,
    });
  });

  it("keeps the coming-soon release badge and labels the controls in English", async () => {
    await i18n.changeLanguage("en");
    renderRow([summary(5, "Western Horizon", "COMING_SOON")]);
    expect(screen.getByText(`Release: ${formatDayMonth("2026-11-28", "en")}`)).toBeInTheDocument();
    expect(screen.queryByText("Book tickets")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Previous poster page" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Next poster page" })).toBeInTheDocument();
  });
});
