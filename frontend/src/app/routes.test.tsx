import { QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { createMemoryRouter, RouterProvider } from "react-router";
import { describe, expect, it } from "vitest";
import { createQueryClient } from "@/lib/queryClient";
import { appRoutes } from "./router";

const placeholderRoutes: Array<[string, string]> = [
  ["/booking/42", "Đặt vé"],
  ["/checkout/11111111-1111-4111-8111-111111111111", "Thanh toán"],
  ["/checkout/11111111-1111-4111-8111-111111111111/result", "Kết quả thanh toán"],
  ["/pay/mock/7", "Thanh toán thử"],
  ["/bookings/lookup", "Tìm vé"],
  ["/membership", "Hội viên"],
  ["/account", "Tài khoản"],
  ["/missing-page", "Không tìm thấy trang"],
  ["/admin/login", "Đăng nhập quản trị"],
  ["/admin", "Tổng quan"],
  ["/admin/movies", "Phim"],
  ["/admin/rooms", "Phòng chiếu"],
  ["/admin/showtimes", "Suất chiếu"],
  ["/admin/templates", "Mẫu suất chiếu"],
  ["/admin/pricing", "Giá vé"],
  ["/admin/snacks", "Bắp nước"],
  ["/admin/bookings", "Đơn đặt vé"],
  ["/admin/audit-log", "Nhật ký"],
];

const featureRoutes = ["/", "/movies/dune-part-two", "/cinema"];

function renderAt(path: string) {
  const router = createMemoryRouter(appRoutes, { initialEntries: [path] });
  render(
    <QueryClientProvider client={createQueryClient()}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
}

describe("routes", () => {
  it.each(placeholderRoutes)("renders the placeholder for %s", async (path, title) => {
    renderAt(path);
    expect(await screen.findByRole("heading", { level: 1, name: title })).toBeInTheDocument();
  });

  it.each(featureRoutes)("renders a page heading for %s", async (path) => {
    renderAt(path);
    expect(await screen.findByRole("heading", { level: 1 })).toBeInTheDocument();
  });
});
