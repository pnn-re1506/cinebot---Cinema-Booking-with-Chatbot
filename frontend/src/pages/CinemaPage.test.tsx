import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { renderCatalog } from "@/features/movies/renderCatalog";

describe("CinemaPage", () => {
  it("renders the cinema contract", async () => {
    renderCatalog("/cinema");

    expect(await screen.findByRole("heading", { name: "CineBot Lumière" })).toBeInTheDocument();
    expect(screen.getByText("123 Đường Demo, Quận 1, TP.HCM")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "028 0000 0000" })).toHaveAttribute("href", "tel:02800000000");
    expect(screen.getByText(/08:30/)).toHaveTextContent(/24:00/);
    const map = screen.getByRole("link", { name: /Xem bản đồ/ });
    expect(map).toHaveAttribute("href", "https://maps.example.org/?q=CineBot+Lumiere");

    expect(screen.getByRole("heading", { name: "Room 1" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Room 2" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Room 3" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Room 4" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Room 5" })).toBeInTheDocument();
    expect(screen.getByText("176 chỗ")).toBeInTheDocument();
    expect(screen.getByText("140 chỗ")).toBeInTheDocument();
    expect(screen.getAllByText("108 chỗ")).toHaveLength(2);
    expect(screen.getByText("70 chỗ")).toBeInTheDocument();
    expect(screen.getByText("160 ghế đơn · 8 ghế đôi")).toBeInTheDocument();
    expect(screen.getByText("60 ghế đơn · 5 ghế đôi")).toBeInTheDocument();
  });
});
