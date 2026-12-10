import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router";
import { describe, expect, it, vi } from "vitest";
import i18n from "@/i18n";
import type { Schemas } from "@/lib/api/types";
import { HeroCarousel } from "./HeroCarousel";
import { installPointerPolyfills } from "./renderCatalog";

function movie(
  overrides: Partial<Schemas["MovieSummary"]> &
    Pick<Schemas["MovieSummary"], "id" | "slug" | "title">,
): Schemas["MovieSummary"] {
  return {
    originalTitle: overrides.title,
    status: "NOW_SHOWING",
    ageRating: "T13",
    durationMin: 125,
    genres: [{ code: "drama", name: "Chính kịch" }],
    countryCode: "VN",
    audioLanguage: "vi",
    subtitleLanguage: null,
    releaseDate: "2026-12-01",
    posterUrl: `https://cdn.example.org/posters/${overrides.id}.jpg`,
    backdropUrl: `https://cdn.example.org/backdrops/${overrides.id}.jpg`,
    trailerYoutubeId: "trailer-id",
    synopsis: `Tóm tắt ${overrides.title}`,
    directors: ["Lan Phạm"],
    ...overrides,
  };
}

const films = [
  movie({ id: 1, slug: "quiet-orbit", title: "Quỹ Đạo Lặng", trailerYoutubeId: "ysz5S6PUM-U" }),
  movie({
    id: 2,
    slug: "paper-lanterns",
    title: "Đèn Giấy",
    ageRating: "T16",
    genres: [{ code: "romance", name: "Lãng mạn" }],
  }),
  movie({
    id: 3,
    slug: "north-station",
    title: "Ga Phía Bắc",
    trailerYoutubeId: null,
    backdropUrl: null,
  }),
];

function renderHero(movies: Schemas["MovieSummary"][], onWatchTrailer = vi.fn()) {
  installPointerPolyfills();
  return render(
    <MemoryRouter>
      <HeroCarousel movies={movies} onWatchTrailer={onWatchTrailer} />
    </MemoryRouter>,
  );
}

describe("HeroCarousel", () => {
  it("switches movies with arrows and dots, and stops at the ends", async () => {
    const user = userEvent.setup();
    renderHero(films);

    expect(screen.getByRole("heading", { name: "Quỹ Đạo Lặng" })).toBeInTheDocument();
    expect(screen.getByText("Tóm tắt Quỹ Đạo Lặng")).toHaveClass("line-clamp-2");
    expect(screen.getByRole("button", { name: "Phim trước" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Xem phim 1 trên 3, Quỹ Đạo Lặng" })).toHaveAttribute(
      "aria-current",
      "true",
    );

    await user.click(screen.getByRole("button", { name: "Phim sau" }));
    expect(screen.getByRole("heading", { name: "Đèn Giấy" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Xem phim 2 trên 3, Đèn Giấy" })).toHaveAttribute(
      "aria-current",
      "true",
    );
    expect(
      screen.getByRole("button", { name: "Xem phim 1 trên 3, Quỹ Đạo Lặng" }),
    ).not.toHaveAttribute("aria-current");

    await user.click(screen.getByRole("button", { name: "Xem phim 3 trên 3, Ga Phía Bắc" }));
    expect(screen.getByRole("heading", { name: "Ga Phía Bắc" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Phim sau" })).toBeDisabled();
    expect(screen.queryByRole("button", { name: "Xem trailer" })).not.toBeInTheDocument();
    expect(document.querySelector("img")).toHaveAttribute(
      "src",
      "https://cdn.example.org/posters/3.jpg",
    );

    await user.click(screen.getByRole("button", { name: "Phim trước" }));
    expect(screen.getByRole("heading", { name: "Đèn Giấy" })).toBeInTheDocument();
  });

  it("does not autoplay", () => {
    vi.useFakeTimers();
    try {
      renderHero(films);
      expect(screen.getByRole("heading", { name: "Quỹ Đạo Lặng" })).toBeInTheDocument();
      vi.advanceTimersByTime(20_000);
      expect(screen.getByRole("heading", { name: "Quỹ Đạo Lặng" })).toBeInTheDocument();
    } finally {
      vi.useRealTimers();
    }
  });

  it("switches the focused carousel with the arrow keys", async () => {
    const user = userEvent.setup();
    renderHero(films);
    const hero = screen.getByRole("region", { name: "Phim đang chiếu" });
    expect(hero).toHaveAttribute("aria-roledescription", "băng chuyền");
    expect(screen.getByRole("group", { name: "1 trên 3, Quỹ Đạo Lặng" })).toHaveClass(
      "motion-safe:duration-200",
    );
    expect(screen.getByRole("group", { name: "1 trên 3, Quỹ Đạo Lặng" })).toHaveAttribute(
      "aria-roledescription",
      "trang chiếu",
    );
    screen.getByRole("button", { name: "Phim sau" }).focus();
    await user.keyboard("{ArrowRight}");
    expect(screen.getByRole("heading", { name: "Đèn Giấy" })).toBeInTheDocument();
    await user.keyboard("{ArrowLeft}");
    expect(screen.getByRole("heading", { name: "Quỹ Đạo Lặng" })).toBeInTheDocument();
  });

  it("uses the poster when the backdrop is missing", () => {
    const withoutBackdrop = films[2];
    if (!withoutBackdrop) {
      throw new Error("Missing fixture");
    }
    renderHero([withoutBackdrop]);
    expect(document.querySelector("img")).toHaveAttribute(
      "src",
      "https://cdn.example.org/posters/3.jpg",
    );
    expect(document.querySelector("img")).toHaveAttribute("alt", "");
    expect(screen.getByRole("button", { name: "Phim trước" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Phim sau" })).toBeDisabled();
    expect(screen.queryByRole("button", { name: "Xem trailer" })).not.toBeInTheDocument();
  });

  it("calls the trailer callback for the current movie", async () => {
    const user = userEvent.setup();
    const onWatchTrailer = vi.fn();
    const withTrailer = films[0];
    if (!withTrailer) {
      throw new Error("Missing fixture");
    }
    renderHero([withTrailer], onWatchTrailer);
    expect(document.querySelector("img")).toHaveAttribute(
      "src",
      "https://cdn.example.org/backdrops/1.jpg",
    );
    await user.click(screen.getByRole("button", { name: "Xem trailer" }));
    expect(onWatchTrailer).toHaveBeenCalledWith("ysz5S6PUM-U", "Quỹ Đạo Lặng");
  });

  it("labels the controls in English", async () => {
    await i18n.changeLanguage("en");
    renderHero(films);
    expect(screen.getByRole("region", { name: "Now showing movies" })).toHaveAttribute(
      "aria-roledescription",
      "carousel",
    );
    expect(screen.getByRole("button", { name: "Previous movie" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Next movie" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Show movie 1 of 3, Quỹ Đạo Lặng" })).toHaveAttribute(
      "aria-current",
      "true",
    );
    expect(screen.getByRole("group", { name: "1 of 3, Quỹ Đạo Lặng" })).toHaveAttribute(
      "aria-roledescription",
      "slide",
    );
  });
});
