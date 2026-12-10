import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router";
import { afterEach, describe, expect, it } from "vitest";
import i18n from "@/i18n";
import { Footer } from "./Footer";

function renderFooter() {
  return render(
    <MemoryRouter>
      <Footer />
    </MemoryRouter>,
  );
}

describe("Footer", () => {
  afterEach(async () => {
    await i18n.changeLanguage("vi");
  });

  it("credits TMDB with an external link that opens in a new tab", () => {
    renderFooter();

    expect(screen.getByText(/không được TMDB xác nhận hay chứng nhận/)).toBeInTheDocument();
    const link = screen.getByRole("link", { name: "The Movie Database (TMDB)" });
    expect(link).toHaveAttribute("href", "https://www.themoviedb.org");
    expect(link).toHaveAttribute("target", "_blank");
    expect(link).toHaveAttribute("rel", "noopener noreferrer");
  });

  it("shows the TMDB notice in English", async () => {
    await i18n.changeLanguage("en");
    renderFooter();

    expect(screen.getByText(/not endorsed or certified by TMDB/)).toBeInTheDocument();
  });

  it("exposes cinema detail links by their visible text", () => {
    renderFooter();

    const links = screen.getAllByRole("link", { name: "Xem thông tin rạp" });
    expect(links).toHaveLength(2);
    for (const link of links) {
      expect(link).toHaveAttribute("href", "/cinema");
    }
    expect(screen.queryByRole("link", { name: "Địa chỉ" })).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Hotline" })).not.toBeInTheDocument();
  });
});
