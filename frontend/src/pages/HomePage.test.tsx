import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { delay, http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import i18n from "@/i18n";
import type { Schemas } from "@/lib/api/types";
import { listMoviesPayload } from "@/mocks/handlers/catalog";
import { server } from "@/mocks/server";
import { renderCatalog } from "@/features/movies/renderCatalog";

const DUNE_VI = "Dune: Hành Tinh Cát – Phần Hai";
const DUNE_EN = "Dune: Part Two";

describe("HomePage", () => {
  it("switches between now showing and coming soon, including the addressable tab", async () => {
    const user = userEvent.setup();
    renderCatalog("/?tab=coming-soon");

    expect(await screen.findAllByRole("heading", { name: "Chân Trời Tây" })).not.toHaveLength(0);
    expect(screen.getByRole("tab", { name: "Sắp chiếu" })).toHaveAttribute("aria-selected", "true");
    expect(screen.queryAllByRole("heading", { name: DUNE_VI })).toHaveLength(0);

    await user.click(screen.getByRole("tab", { name: "Đang chiếu" }));
    expect(await screen.findAllByRole("heading", { name: DUNE_VI })).not.toHaveLength(0);
    expect(screen.queryAllByRole("heading", { name: "Chân Trời Tây" })).toHaveLength(0);
  });

  it("filters the grid with genre chips", async () => {
    const user = userEvent.setup();
    renderCatalog("/");
    await screen.findAllByRole("heading", { name: DUNE_VI });

    await user.click(screen.getByRole("button", { name: "Lãng mạn" }));
    expect(screen.queryAllByRole("heading", { name: DUNE_VI })).toHaveLength(0);
    expect(screen.getAllByRole("heading", { name: "Đèn Giấy" }).length).toBeGreaterThan(0);

    await user.click(screen.getByRole("button", { name: "Tất cả" }));
    expect(screen.getAllByRole("heading", { name: DUNE_VI }).length).toBeGreaterThan(0);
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

  it("shows a skeleton, then an empty catalogue", async () => {
    server.use(
      http.get("/api/movies", async () => {
        await delay(80);
        return HttpResponse.json([]);
      }),
    );
    renderCatalog("/");
    expect(screen.getByRole("status", { name: "Đang tải phim" })).toBeInTheDocument();
    expect(await screen.findByText("Chưa có phim trong mục này")).toBeInTheDocument();
  });

  it("shows an error code and retries", async () => {
    const user = userEvent.setup();
    let attempts = 0;
    server.use(
      http.get("/api/movies", () => {
        attempts += 1;
        if (attempts === 1) {
          const body: Schemas["Problem"] = {
            type: "about:blank",
            title: "Error",
            status: 500,
            code: "INTERNAL_ERROR",
          };
          return HttpResponse.json(body, { status: 500 });
        }
        return HttpResponse.json(listMoviesPayload("vi", "NOW_SHOWING"));
      }),
    );
    renderCatalog("/");
    expect(await screen.findByRole("alert")).toHaveTextContent("Đã có lỗi. Bạn thử lại sau.");
    await user.click(screen.getByRole("button", { name: "Thử lại" }));
    const title = listMoviesPayload("vi", "NOW_SHOWING")[0]?.title ?? "";
    expect((await screen.findAllByRole("heading", { name: title })).length).toBeGreaterThan(0);
  });

  it("refetches localised titles when the language changes", async () => {
    renderCatalog("/");
    expect((await screen.findAllByRole("heading", { name: DUNE_VI })).length).toBeGreaterThan(0);

    await i18n.changeLanguage("en");
    expect((await screen.findAllByRole("heading", { name: DUNE_EN })).length).toBeGreaterThan(0);
    expect(screen.queryAllByRole("heading", { name: DUNE_VI })).toHaveLength(0);
  });
});
