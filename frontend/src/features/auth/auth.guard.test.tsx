import { QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it } from "vitest";
import { Outlet, RouterProvider, createMemoryRouter } from "react-router";
import { ProtectedRoute } from "@/app/ProtectedRoute";
import i18n from "@/i18n";
import { createQueryClient } from "@/lib/queryClient";
import { resetAuthHandlers } from "@/mocks/handlers/auth";
import { AdminLoginPage } from "@/pages/admin/AdminLoginPage";
import { AccountMenu } from "./AccountMenu";
import { AuthProvider } from "./AuthProvider";
import { installAuthBridge, login, resetAuthForTests } from "./session";
import { useAuthStore } from "./store";

function renderAt(path: string) {
  const queryClient = createQueryClient();
  const router = createMemoryRouter(
    [
      {
        path: "/",
        element: (
          <>
            <AccountMenu />
            <Outlet />
          </>
        ),
        children: [
          { index: true, element: <h1>Home</h1> },
          {
            element: <ProtectedRoute />,
            children: [{ path: "account", element: <h1>Account</h1> }],
          },
        ],
      },
      { path: "/admin/login", element: <AdminLoginPage /> },
      {
        path: "/admin",
        element: <ProtectedRoute />,
        children: [
          { index: true, element: <h1>Admin</h1> },
          { path: "movies", element: <h1>Movies</h1> },
        ],
      },
    ],
    { initialEntries: [path] },
  );

  render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <RouterProvider router={router} />
      </AuthProvider>
    </QueryClientProvider>,
  );

  return { router, queryClient };
}

describe("auth guards", () => {
  beforeEach(async () => {
    resetAuthHandlers();
    resetAuthForTests();
    installAuthBridge();
    await i18n.changeLanguage("en");
  });

  it("sends an anonymous visitor home and opens the sign-in modal", async () => {
    const { router } = renderAt("/account");

    expect(await screen.findByRole("dialog", { name: "Your account" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/");
    expect(screen.queryByRole("heading", { name: "Account" })).not.toBeInTheDocument();
    expect(useAuthStore.getState().returnTo).toBe("/account");
  });

  it("sends anonymous and non-admin visitors to the admin login with returnTo", async () => {
    const anonymous = renderAt("/admin/movies");
    expect(await screen.findByRole("heading", { name: "Admin sign in" })).toBeInTheDocument();
    expect(anonymous.router.state.location.pathname).toBe("/admin/login");
    expect(new URLSearchParams(anonymous.router.state.location.search).get("returnTo")).toBe("/admin/movies");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();

    cleanup();
    resetAuthHandlers();
    resetAuthForTests();
    installAuthBridge();
    await login({ email: "member@cinebot.demo", password: "Demo1234" });
    const member = renderAt("/admin");
    expect(await screen.findByRole("heading", { name: "Admin sign in" })).toBeInTheDocument();
    expect(member.router.state.location.pathname).toBe("/admin/login");
    expect(new URLSearchParams(member.router.state.location.search).get("returnTo")).toBe("/admin");
  });

  it("lets an admin through and redirects an admin login to returnTo", async () => {
    await login({ email: "admin@cinebot.demo", password: "Demo1234" });
    const admin = renderAt("/admin");
    expect(await screen.findByRole("heading", { name: "Admin" })).toBeInTheDocument();
    expect(admin.router.state.location.pathname).toBe("/admin");

    cleanup();
    resetAuthHandlers();
    resetAuthForTests();
    installAuthBridge();
    const { router } = renderAt("/admin/login?returnTo=/admin/movies");
    const user = userEvent.setup();
    await user.type(await screen.findByLabelText("Email"), "admin@cinebot.demo");
    await user.type(screen.getByLabelText("Password"), "Demo1234");
    await user.click(screen.getByRole("button", { name: "Sign in" }));

    expect(await screen.findByRole("heading", { name: "Movies" })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe("/admin/movies");
  });

  it("shows a not-authorised message when a customer signs in on the admin page", async () => {
    renderAt("/admin/login");
    const user = userEvent.setup();
    await user.type(await screen.findByLabelText("Email"), "member@cinebot.demo");
    await user.type(screen.getByLabelText("Password"), "Demo1234");
    await user.click(screen.getByRole("button", { name: "Sign in" }));

    expect(await screen.findByRole("alert")).toHaveTextContent(/cannot open the admin area/);
    expect(screen.getByRole("heading", { name: "Admin sign in" })).toBeInTheDocument();
    expect(useAuthStore.getState().user?.role).toBe("CUSTOMER");
  });

  it("logs out, clears the session, and drops user-scoped queries", async () => {
    await login({ email: "member@cinebot.demo", password: "Demo1234" });
    const { queryClient } = renderAt("/");
    queryClient.setQueryData(["me", "profile"], { email: "member@cinebot.demo" });
    queryClient.setQueryData(["catalog", "movies"], { items: [] });

    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: /Demo Member/ }));
    await user.click(await screen.findByRole("menuitem", { name: "Log out" }));

    expect(await screen.findByRole("button", { name: "Sign in" })).toBeInTheDocument();
    await waitFor(() => {
      expect(useAuthStore.getState()).toMatchObject({
        status: "anonymous",
        accessToken: null,
        user: null,
      });
    });
    expect(queryClient.getQueryData(["me", "profile"])).toBeUndefined();
    expect(queryClient.getQueryData(["catalog", "movies"])).toEqual({ items: [] });
  });
});
