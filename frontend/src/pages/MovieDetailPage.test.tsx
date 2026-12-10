import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { addCinemaDays, cinemaDateISO, formatDateStripLabel, formatFullDate } from "@/lib/dates";
import { renderCatalog } from "@/features/movies/renderCatalog";
import { server } from "@/mocks/server";

const DUNE_VI = "Dune: Hành Tinh Cát – Phần Hai";

describe("MovieDetailPage", () => {
  it("loads the trailer iframe only after the play control and closes it with Escape", async () => {
    const user = userEvent.setup();
    renderCatalog("/movies/dune-part-two");

    expect(await screen.findByRole("heading", { name: DUNE_VI })).toBeInTheDocument();
    expect(screen.getByText("Denis Villeneuve")).toBeInTheDocument();
    expect(screen.getByText(/Zendaya/)).toBeInTheDocument();
    expect(screen.getByText(/Paul Atreides hợp lực/)).toBeInTheDocument();
    expect(document.querySelector("iframe")).toBeNull();

    await user.click(screen.getByRole("button", { name: "Phát trailer" }));
    const frame = await screen.findByTitle(`Trailer ${DUNE_VI}`);
    expect(frame).toHaveAttribute("src", "https://www.youtube-nocookie.com/embed/Way9Dexny3w");
    const dialog = screen.getByRole("dialog");
    expect(dialog.contains(document.activeElement)).toBe(true);

    await user.keyboard("{Escape}");
    await waitFor(() => {
      expect(document.querySelector("iframe")).toBeNull();
    });
  });

  it("filters showtimes from the date strip and disables showtimes that cannot be booked", async () => {
    const user = userEvent.setup();
    renderCatalog("/movies/dune-part-two");
    await screen.findByRole("heading", { name: DUNE_VI });

    const tomorrow = formatDateStripLabel(addCinemaDays(cinemaDateISO(), 1), "vi");
    const later = formatDateStripLabel(addCinemaDays(cinemaDateISO(), 2), "vi");
    const closedDay = formatDateStripLabel(addCinemaDays(cinemaDateISO(), 6), "vi");

    expect(screen.getByRole("button", { name: closedDay })).toBeDisabled();
    await user.click(screen.getByRole("button", { name: tomorrow }));

    expect(screen.getByText("14:10")).toBeInTheDocument();
    const available = screen.getAllByRole("link", { name: /Còn vé/ });
    expect(available.length).toBeGreaterThan(0);
    for (const link of available) {
      expect(link).toHaveAttribute("href", expect.stringMatching(/^\/booking\/\d+$/));
    }
    expect(screen.getByRole("link", { name: /Sắp hết/ })).toHaveAttribute("href", expect.stringMatching(/^\/booking\/\d+$/));
    expect(screen.getByRole("button", { name: /Hết vé/ })).toBeDisabled();
    expect(screen.getByRole("button", { name: /Ngừng bán/ })).toBeDisabled();
    expect(screen.queryByRole("link", { name: /Hết vé/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /Ngừng bán/ })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: later }));
    expect(screen.queryByText("14:10")).not.toBeInTheDocument();
    expect(screen.getByText("15:20")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Hết vé/ })).not.toBeInTheDocument();
  });

  it("lets the server pick the first showtime day instead of trusting the device clock", async () => {
    const showtimeUrls: URL[] = [];
    const record = ({ request }: { request: Request }) => {
      const url = new URL(request.url);
      if (url.pathname.endsWith("/showtimes")) {
        showtimeUrls.push(url);
      }
    };
    server.events.on("request:start", record);
    try {
      renderCatalog("/movies/dune-part-two");
      await screen.findByRole("group", { name: "Chọn ngày" });

      expect(showtimeUrls.length).toBeGreaterThan(0);
      for (const url of showtimeUrls) {
        expect(url.searchParams.has("from")).toBe(false);
        expect(url.searchParams.get("days")).toBe("7");
      }
    } finally {
      server.events.removeListener("request:start", record);
    }
  });

  it("shows the release date and no showtimes for a coming-soon movie", async () => {
    renderCatalog("/movies/horizon-west");
    expect(await screen.findByRole("heading", { name: "Chân Trời Tây" })).toBeInTheDocument();
    const date = formatFullDate(addCinemaDays(cinemaDateISO(), 18), "vi");
    expect(screen.getByText("Chưa có suất chiếu")).toBeInTheDocument();
    expect(screen.getByText(`Phim khởi chiếu ngày ${date}`)).toBeInTheDocument();
    expect(screen.queryByRole("group", { name: "Chọn ngày" })).not.toBeInTheDocument();
  });

  it("says when a trailer is not available", async () => {
    renderCatalog("/movies/north-station");
    expect(await screen.findByText("Chưa có trailer")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Phát trailer" })).not.toBeInTheDocument();
    expect(document.querySelector("iframe")).toBeNull();
  });

  it("shows a not-found state for an unknown slug", async () => {
    renderCatalog("/movies/missing-film");
    expect(await screen.findByRole("heading", { name: "Không tìm thấy phim này" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Về trang chủ" })).toHaveAttribute("href", "/");
  });
});
