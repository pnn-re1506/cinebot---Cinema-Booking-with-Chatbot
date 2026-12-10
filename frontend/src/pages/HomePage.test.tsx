import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { delay, http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import i18n from "@/i18n";
import { formatDuration } from "@/lib/dates";
import type { Schemas } from "@/lib/api/types";
import { listMoviesPayload } from "@/mocks/handlers/catalog";
import { server } from "@/mocks/server";
import { renderCatalog } from "@/features/movies/renderCatalog";

const DUNE_VI = "Dune: Hành Tinh Cát – Phần Hai";
const DUNE_EN = "Dune: Part Two";

function problem(): Schemas["Problem"] {
  return {
    type: "about:blank",
    title: "Error",
    status: 500,
    code: "INTERNAL_ERROR",
  };
}

describe("HomePage", () => {
  it("moves the now-showing hero with arrows, dots, and arrow keys", async () => {
    const user = userEvent.setup();
    const movies = listMoviesPayload("vi", "NOW_SHOWING");
    const first = movies[0];
    const second = movies[1];
    const last = movies[movies.length - 1];
    if (!first || !second || !last) {
      throw new Error("The now-showing catalogue needs at least two movies");
    }
    renderCatalog("/");

    const hero = await screen.findByRole("region", { name: "Phim đang chiếu" });
    expect(hero).toHaveAttribute("aria-roledescription", "băng chuyền");
    expect(within(hero).getByRole("heading", { level: 1, name: first.title })).toBeInTheDocument();
    expect(within(hero).getByText("Đang chiếu")).toBeInTheDocument();
    expect(within(hero).getByText(first.synopsis)).toHaveClass("line-clamp-2");
    expect(within(hero).getByText(`Đạo diễn ${first.directors.join(", ")}`)).toBeInTheDocument();
    expect(
      within(hero).getByText(first.genres.map((genre) => genre.name).join(", ")),
    ).toBeInTheDocument();
    expect(within(hero).getByText(formatDuration(first.durationMin, "vi"))).toBeInTheDocument();
    expect(within(hero).getByRole("link", { name: "Đặt vé" })).toHaveAttribute(
      "href",
      `/movies/${first.slug}`,
    );
    expect(hero.querySelector("img")).toHaveAttribute("src", first.backdropUrl ?? first.posterUrl);
    const firstDot = within(hero).getByRole("button", {
      name: `Xem phim 1 trên ${movies.length}, ${first.title}`,
    });
    expect(firstDot).toHaveAttribute("aria-current", "true");
    expect(within(hero).getByRole("button", { name: "Phim trước" })).toBeDisabled();

    await user.click(within(hero).getByRole("button", { name: "Phim sau" }));
    expect(within(hero).getByRole("heading", { level: 1, name: second.title })).toBeInTheDocument();
    expect(
      within(hero).getByRole("button", {
        name: `Xem phim 2 trên ${movies.length}, ${second.title}`,
      }),
    ).toHaveAttribute("aria-current", "true");

    within(hero).getByRole("button", { name: "Phim sau" }).focus();
    await user.keyboard("{ArrowLeft}");
    expect(within(hero).getByRole("heading", { level: 1, name: first.title })).toBeInTheDocument();
    await user.keyboard("{ArrowRight}");
    expect(within(hero).getByRole("heading", { level: 1, name: second.title })).toBeInTheDocument();

    const lastDot = within(hero).getByRole("button", {
      name: `Xem phim ${movies.length} trên ${movies.length}, ${last.title}`,
    });
    await user.click(lastDot);
    expect(lastDot).toHaveAttribute("aria-current", "true");
    expect(within(hero).getByRole("button", { name: "Phim sau" })).toBeDisabled();
    expect(
      within(hero).getByRole("group", {
        name: `${movies.length} trên ${movies.length}, ${last.title}`,
      }),
    ).toHaveAttribute("aria-roledescription", "trang chiếu");
  });

  it("opens the trailer dialog and hides the control when a movie has no trailer", async () => {
    const user = userEvent.setup();
    const movies = listMoviesPayload("vi", "NOW_SHOWING");
    const withTrailer = movies.find((movie) => movie.trailerYoutubeId);
    const withoutTrailer = movies.find((movie) => !movie.trailerYoutubeId);
    if (!withTrailer || !withoutTrailer) {
      throw new Error("The catalogue needs a movie with a trailer and one without");
    }
    renderCatalog("/");
    const hero = await screen.findByRole("region", { name: "Phim đang chiếu" });
    const withIndex = movies.findIndex((movie) => movie.id === withTrailer.id);
    const withoutIndex = movies.findIndex((movie) => movie.id === withoutTrailer.id);

    await user.click(
      within(hero).getByRole("button", {
        name: `Xem phim ${withIndex + 1} trên ${movies.length}, ${withTrailer.title}`,
      }),
    );
    await user.click(within(hero).getByRole("button", { name: "Xem trailer" }));
    const frame = await screen.findByTitle(`Trailer ${withTrailer.title}`);
    expect(frame).toHaveAttribute(
      "src",
      `https://www.youtube-nocookie.com/embed/${withTrailer.trailerYoutubeId ?? ""}`,
    );

    await user.keyboard("{Escape}");
    await waitFor(() => {
      expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    });
    await user.click(
      within(hero).getByRole("button", {
        name: `Xem phim ${withoutIndex + 1} trên ${movies.length}, ${withoutTrailer.title}`,
      }),
    );
    expect(within(hero).queryByRole("button", { name: "Xem trailer" })).not.toBeInTheDocument();
  });

  it("keeps the now-showing hero while tabs and genres change the poster row", async () => {
    const user = userEvent.setup();
    const featured = listMoviesPayload("vi", "NOW_SHOWING")[0];
    const coming = listMoviesPayload("vi", "COMING_SOON")[0];
    const romance = listMoviesPayload("vi", "NOW_SHOWING", "romance");
    if (!featured || !coming || romance.length === 0) {
      throw new Error("The catalogue fixtures are incomplete");
    }
    renderCatalog("/?tab=coming-soon");

    expect(
      await screen.findByRole("heading", { level: 1, name: featured.title }),
    ).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Sắp chiếu" })).toHaveAttribute("aria-selected", "true");
    expect(screen.getAllByRole("heading", { level: 3, name: coming.title }).length).toBeGreaterThan(
      0,
    );
    expect(screen.getAllByText(/Khởi chiếu/).length).toBeGreaterThan(0);
    expect(screen.queryAllByRole("heading", { level: 3, name: DUNE_VI })).toHaveLength(0);

    await user.click(screen.getByRole("tab", { name: "Đang chiếu" }));
    expect(await screen.findByRole("heading", { level: 3, name: DUNE_VI })).toBeInTheDocument();
    expect(screen.queryAllByRole("heading", { level: 3, name: coming.title })).toHaveLength(0);
    expect(screen.getByRole("heading", { level: 1, name: featured.title })).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Lãng mạn" }));
    expect(screen.getByRole("heading", { level: 1, name: featured.title })).toBeInTheDocument();
    for (const movie of romance) {
      expect(
        screen.getAllByRole("heading", { level: 3, name: movie.title }).length,
      ).toBeGreaterThan(0);
    }
    expect(screen.queryAllByRole("heading", { level: 3, name: DUNE_VI })).toHaveLength(0);

    await user.click(screen.getByRole("button", { name: "Tất cả" }));
    expect(screen.getAllByRole("heading", { level: 3, name: DUNE_VI }).length).toBeGreaterThan(0);
  });

  it("keeps movie info reachable from the keyboard", async () => {
    const user = userEvent.setup();
    renderCatalog("/");
    const links = await screen.findAllByRole("link", { name: DUNE_VI });
    const card = links.find((link) => link.hasAttribute("aria-describedby"));
    expect(card).toBeDefined();
    card?.focus();
    expect(card).toHaveFocus();
    expect(card).toHaveAccessibleDescription(/Khoa học viễn tưởng/);

    const details = screen.getByRole("button", { name: `Thông tin phim ${DUNE_VI}` });
    details.focus();
    await user.keyboard("{Enter}");
    expect(details).toHaveAttribute("aria-expanded", "true");
  });

  it("shows skeletons, then hides the hero when the catalogue is empty", async () => {
    server.use(
      http.get("/api/movies", async () => {
        await delay(80);
        return HttpResponse.json([]);
      }),
    );
    renderCatalog("/");
    expect(screen.getByRole("status", { name: "Đang tải phim" })).toBeInTheDocument();
    expect(screen.getByRole("status", { name: "Đang tải phần giới thiệu" })).toBeInTheDocument();
    expect(await screen.findByText("Chưa có phim trong mục này")).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Phim đang chiếu" })).not.toBeInTheDocument();
  });

  it("shows an error code and retries both the hero and the row", async () => {
    const user = userEvent.setup();
    let attempts = 0;
    server.use(
      http.get("/api/movies", () => {
        attempts += 1;
        if (attempts === 1) {
          return HttpResponse.json(problem(), { status: 500 });
        }
        return HttpResponse.json(listMoviesPayload("vi", "NOW_SHOWING"));
      }),
    );
    renderCatalog("/");
    const alerts = await screen.findAllByRole("alert");
    expect(alerts).toHaveLength(2);
    expect(alerts[0]).toHaveTextContent("Đã có lỗi. Bạn thử lại sau.");
    const retry = screen.getAllByRole("button", { name: "Thử lại" })[0];
    if (!retry) {
      throw new Error("Missing retry button");
    }
    await user.click(retry);
    const title = listMoviesPayload("vi", "NOW_SHOWING")[0]?.title ?? "";
    expect(await screen.findByRole("heading", { level: 1, name: title })).toBeInTheDocument();
  });

  it("shows a hero error without blocking the coming-soon row", async () => {
    const user = userEvent.setup();
    let heroAttempts = 0;
    server.use(
      http.get("/api/movies", ({ request }) => {
        const status = new URL(request.url).searchParams.get("status");
        if (status === "COMING_SOON") {
          return HttpResponse.json(listMoviesPayload("vi", "COMING_SOON"));
        }
        heroAttempts += 1;
        if (heroAttempts === 1) {
          return HttpResponse.json(problem(), { status: 500 });
        }
        return HttpResponse.json(listMoviesPayload("vi", "NOW_SHOWING"));
      }),
    );
    renderCatalog("/?tab=coming-soon");
    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Chân Trời Tây" })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Phim đang chiếu" })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Thử lại" }));
    const featured = listMoviesPayload("vi", "NOW_SHOWING")[0]?.title ?? "";
    expect(await screen.findByRole("heading", { level: 1, name: featured })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Chân Trời Tây" })).toBeInTheDocument();
  });

  it("refetches localised titles and control labels when the language changes", async () => {
    const viMovies = listMoviesPayload("vi", "NOW_SHOWING");
    const enMovies = listMoviesPayload("en", "NOW_SHOWING");
    const viFeatured = viMovies[0];
    const enFeatured = enMovies[0];
    if (!viFeatured || !enFeatured) {
      throw new Error("Missing featured movie");
    }
    renderCatalog("/");
    expect(
      await screen.findByRole("heading", { level: 1, name: viFeatured.title }),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Phim trước" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Trang áp phích trước" })).toBeInTheDocument();
    expect(screen.getAllByRole("heading", { name: DUNE_VI }).length).toBeGreaterThan(0);

    await i18n.changeLanguage("en");
    expect(
      await screen.findByRole("heading", { level: 1, name: enFeatured.title }),
    ).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: viFeatured.title })).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Previous movie" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Next movie" })).toBeInTheDocument();
    expect(
      screen.getByRole("button", {
        name: `Show movie 1 of ${enMovies.length}, ${enFeatured.title}`,
      }),
    ).toHaveAttribute("aria-current", "true");
    expect(screen.getByRole("button", { name: "Previous poster page" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Next poster page" })).toBeInTheDocument();
    expect(screen.getAllByRole("heading", { name: DUNE_EN }).length).toBeGreaterThan(0);
    expect(screen.queryAllByRole("heading", { name: DUNE_VI })).toHaveLength(0);
  });
});
