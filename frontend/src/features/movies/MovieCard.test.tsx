import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { CatalogLinkProps } from "./CatalogRouterLink";
import { MovieCard } from "./MovieCard";

function anchorLink({ href, className, children, ...rest }: CatalogLinkProps) {
  return (
    <a href={href} className={className} {...rest}>
      {children}
    </a>
  );
}

const card = {
  title: "Đèn Giấy",
  href: "/movies/paper-lanterns",
  posterUrl: "https://cdn.example.org/posters/lantern.jpg",
  ageRating: "T16" as const,
  durationLabel: "1 giờ 58 phút",
  genres: ["Lãng mạn"],
  country: "Việt Nam",
  audio: "Tiếng Việt",
  subtitle: "Không phụ đề",
  renderLink: anchorLink,
};

describe("MovieCard", () => {
  it("exposes hover info from the keyboard and from the details control", async () => {
    const user = userEvent.setup();
    render(<MovieCard {...card} comingSoon={false} />);

    await user.tab();
    const link = screen.getByRole("link", { name: "Đèn Giấy" });
    expect(link).toHaveFocus();
    expect(link).toHaveAttribute("href", "/movies/paper-lanterns");
    expect(link).toHaveAccessibleDescription(/Lãng mạn/);
    expect(link).toHaveAccessibleDescription(/Việt Nam/);
    expect(link).toHaveAccessibleDescription(/Tiếng Việt/);
    expect(link).toHaveAccessibleDescription(/Không phụ đề/);
    expect(link).toHaveAccessibleDescription(/T16/);

    await user.tab();
    const details = screen.getByRole("button", { name: "Thông tin phim Đèn Giấy" });
    expect(details).toHaveFocus();
    await user.keyboard("{Enter}");
    expect(details).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByText("Lãng mạn")).toBeInTheDocument();
  });

  it("shows a release label instead of a booking prompt for coming-soon movies", () => {
    render(<MovieCard {...card} comingSoon releaseLabel="28/11" />);
    expect(screen.getByText("Khởi chiếu 28/11")).toBeInTheDocument();
    expect(screen.queryByText("Đặt vé")).not.toBeInTheDocument();
  });
});
