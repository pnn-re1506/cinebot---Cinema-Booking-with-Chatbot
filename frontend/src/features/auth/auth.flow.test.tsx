import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import type { ReactNode } from "react";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";
import i18n from "@/i18n";
import { createQueryClient } from "@/lib/queryClient";
import { server } from "@/mocks/server";
import { resetAuthHandlers } from "@/mocks/handlers/auth";
import { AccountMenu } from "./AccountMenu";
import { AuthModal } from "./AuthModal";
import { AuthProvider } from "./AuthProvider";
import { installAuthBridge, resetAuthForTests } from "./session";
import { openAuthModal, useAuthStore } from "./store";

function storageText(storage: Storage): string {
  const parts: string[] = [];
  for (let index = 0; index < storage.length; index += 1) {
    const key = storage.key(index);
    if (key) {
      parts.push(key, storage.getItem(key) ?? "");
    }
  }
  return parts.join("\n");
}

function expectTokenOnlyInMemory(token: string): void {
  expect(token.length).toBeGreaterThan(0);
  expect(storageText(localStorage)).not.toContain(token);
  expect(storageText(sessionStorage)).not.toContain(token);
}

function renderAuth(ui: ReactNode, client: QueryClient = createQueryClient()) {
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>{ui}</MemoryRouter>
    </QueryClientProvider>,
  );
}

async function openSignIn(user: ReturnType<typeof userEvent.setup>): Promise<HTMLElement> {
  await user.click(screen.getByRole("button", { name: "Sign in" }));
  return screen.findByRole("dialog", { name: "Your account" });
}

describe("auth forms", () => {
  beforeEach(async () => {
    resetAuthHandlers();
    resetAuthForTests();
    installAuthBridge();
    await i18n.changeLanguage("en");
  });

  it("logs in and keeps the access token out of web storage", async () => {
    const user = userEvent.setup();
    const setItem = viSpy();
    renderAuth(
      <>
        <AccountMenu />
        <AuthModal />
      </>,
    );

    const dialog = await openSignIn(user);
    await user.type(within(dialog).getByLabelText("Email"), "member@cinebot.demo");
    await user.type(within(dialog).getByLabelText("Password"), "Demo1234");
    await user.click(within(dialog).getByRole("button", { name: "Sign in" }));

    expect(await screen.findByRole("button", { name: /Demo Member/ })).toBeInTheDocument();
    const token = useAuthStore.getState().accessToken;
    expect(token).toEqual(expect.any(String));
    expect(useAuthStore.getState().status).toBe("authenticated");
    expect(useAuthStore.getState().user).toMatchObject({
      email: "member@cinebot.demo",
      fullName: "Demo Member",
      role: "CUSTOMER",
    });
    expectTokenOnlyInMemory(token ?? "");
    for (const call of setItem.mock.calls) {
      expect(call.join(" ")).not.toContain(token);
    }
    setItem.mockRestore();
  });

  it("shows INVALID_CREDENTIALS when the password is wrong", async () => {
    const user = userEvent.setup();
    renderAuth(
      <>
        <AccountMenu />
        <AuthModal />
      </>,
    );
    const dialog = await openSignIn(user);
    await user.type(within(dialog).getByLabelText("Email"), "member@cinebot.demo");
    await user.type(within(dialog).getByLabelText("Password"), "Wrong1234");
    await user.click(within(dialog).getByRole("button", { name: "Sign in" }));

    expect(await within(dialog).findByRole("alert")).toHaveTextContent(
      "That email or password is not right. Try again.",
    );
    expect(useAuthStore.getState().status).not.toBe("authenticated");
    expect(useAuthStore.getState().accessToken).toBeNull();
  });

  it("shows validation errors and does not submit an empty login", async () => {
    const user = userEvent.setup();
    let logins = 0;
    server.use(
      http.post("*/api/auth/login", () => {
        logins += 1;
        return HttpResponse.json({ ok: true });
      }),
    );
    renderAuth(
      <>
        <AccountMenu />
        <AuthModal />
      </>,
    );
    const dialog = await openSignIn(user);
    await user.click(within(dialog).getByRole("button", { name: "Sign in" }));

    expect(within(dialog).getByLabelText("Email")).toHaveAccessibleDescription("Enter a valid email address.");
    expect(within(dialog).getByLabelText("Password")).toHaveAccessibleDescription("Enter your password.");
    expect(logins).toBe(0);
  });

  it("maps server field errors and RATE_LIMITED retry time", async () => {
    const user = userEvent.setup();
    server.use(
      http.post("*/api/auth/login", () =>
        HttpResponse.json(
          {
            type: "about:blank",
            title: "Bad Request",
            status: 400,
            code: "VALIDATION_FAILED",
            fieldErrors: [{ field: "email", code: "Email" }],
          },
          { status: 400, headers: { "Content-Type": "application/problem+json" } },
        ),
      ),
    );
    renderAuth(
      <>
        <AccountMenu />
        <AuthModal />
      </>,
    );
    let dialog = await openSignIn(user);
    await user.type(within(dialog).getByLabelText("Email"), "member@cinebot.demo");
    await user.type(within(dialog).getByLabelText("Password"), "Demo1234");
    await user.click(within(dialog).getByRole("button", { name: "Sign in" }));
    expect(await within(dialog).findByText("Enter a valid email address.")).toBeInTheDocument();

    server.use(
      http.post("*/api/auth/login", () =>
        HttpResponse.json(
          {
            type: "about:blank",
            title: "Too Many Requests",
            status: 429,
            code: "RATE_LIMITED",
          },
          { status: 429, headers: { "Content-Type": "application/problem+json", "Retry-After": "12" } },
        ),
      ),
    );
    dialog = screen.getByRole("dialog", { name: "Your account" });
    await user.click(within(dialog).getByRole("button", { name: "Sign in" }));
    expect(await within(dialog).findByRole("alert")).toHaveTextContent(
      "Too many attempts. Wait 12 seconds, then try again.",
    );
  });

  it("registers a member and reports EMAIL_TAKEN", async () => {
    const user = userEvent.setup();
    renderAuth(
      <>
        <AccountMenu />
        <AuthModal />
      </>,
    );
    await user.click(screen.getByRole("button", { name: "Sign in" }));
    const dialog = await screen.findByRole("dialog", { name: "Your account" });
    await user.click(within(dialog).getByRole("tab", { name: "Create account" }));

    await user.type(within(dialog).getByLabelText("Full name"), "New Member");
    await user.type(within(dialog).getByLabelText("Email"), "Member@cinebot.demo");
    await user.type(within(dialog).getByLabelText("Phone number"), "0901234567");
    await user.type(within(dialog).getByLabelText("Password"), "Demo1234");
    await user.click(within(dialog).getByRole("button", { name: "Create account" }));

    expect(await within(dialog).findByText(/already has an account/)).toBeInTheDocument();
    expect(within(dialog).getByLabelText("Email")).toHaveAccessibleDescription(/already has an account/);

    await user.clear(within(dialog).getByLabelText("Email"));
    await user.type(within(dialog).getByLabelText("Email"), "new@cinebot.demo");
    await user.click(within(dialog).getByRole("button", { name: "Create account" }));

    expect(await screen.findByRole("button", { name: /New Member/ })).toBeInTheDocument();
    expect(useAuthStore.getState().user).toMatchObject({
      email: "new@cinebot.demo",
      role: "CUSTOMER",
    });
    expectTokenOnlyInMemory(useAuthStore.getState().accessToken ?? "");
  });

  it("rejects a register password that misses a digit", async () => {
    const user = userEvent.setup();
    let registers = 0;
    server.use(
      http.post("*/api/auth/register", () => {
        registers += 1;
        return HttpResponse.json({ ok: true });
      }),
    );
    openAuthModal("register");
    renderAuth(<AuthModal />);
    const dialog = await screen.findByRole("dialog", { name: "Your account" });
    await user.type(within(dialog).getByLabelText("Full name"), "New Member");
    await user.type(within(dialog).getByLabelText("Email"), "new@cinebot.demo");
    await user.type(within(dialog).getByLabelText("Phone number"), "0901234567");
    await user.type(within(dialog).getByLabelText("Password"), "longpassword");
    await user.click(within(dialog).getByRole("button", { name: "Create account" }));

    expect(within(dialog).getByLabelText("Password")).toHaveAccessibleDescription(/at least one letter and one digit/);
    expect(registers).toBe(0);
    expect(useAuthStore.getState().accessToken).toBeNull();
  });
});

function viSpy() {
  return vi.spyOn(Storage.prototype, "setItem");
}

describe("auth bootstrap", () => {
  beforeEach(async () => {
    resetAuthHandlers();
    resetAuthForTests();
    installAuthBridge();
    await i18n.changeLanguage("en");
  });

  it("restores the session with one refresh and skips /api/me when the profile is included", async () => {
    const { login } = await import("./session");
    await login({ email: "vip@cinebot.demo", password: "Demo1234" });
    const issued = useAuthStore.getState().accessToken;
    resetAuthForTests();
    installAuthBridge();

    let refreshes = 0;
    let meCalls = 0;
    const onStart = ({ request }: { request: Request }) => {
      const path = new URL(request.url).pathname;
      if (path === "/api/auth/refresh") {
        refreshes += 1;
      }
      if (path === "/api/me") {
        meCalls += 1;
      }
    };
    server.events.on("request:start", onStart);
    try {
      renderAuth(
        <AuthProvider>
          <p>app</p>
        </AuthProvider>,
      );
      await waitFor(() => {
        expect(useAuthStore.getState().status).toBe("authenticated");
      });
      expect(useAuthStore.getState().user?.email).toBe("vip@cinebot.demo");
      expect(useAuthStore.getState().accessToken).toEqual(expect.any(String));
      expect(useAuthStore.getState().accessToken).not.toBe(issued);
      expect(refreshes).toBe(1);
      expect(meCalls).toBe(0);
      expectTokenOnlyInMemory(useAuthStore.getState().accessToken ?? "");
    } finally {
      server.events.removeListener("request:start", onStart);
    }
  });

  it("loads GET /api/me when the refresh response has no profile", async () => {
    let meCalls = 0;
    server.use(
      http.post("*/api/auth/refresh", () =>
        HttpResponse.json({
          accessToken: "atk_profile",
          tokenType: "Bearer",
          expiresIn: 900,
          user: null,
        }),
      ),
      http.get("*/api/me", ({ request }) => {
        meCalls += 1;
        expect(request.headers.get("authorization")).toBe("Bearer atk_profile");
        return HttpResponse.json({
          id: 1,
          email: "member@cinebot.demo",
          fullName: "Demo Member",
          phone: "0900000001",
          preferredLocale: "vi",
          role: "CUSTOMER",
          isVip: false,
          vipUntil: null,
        });
      }),
    );

    renderAuth(
      <AuthProvider>
        <p>app</p>
      </AuthProvider>,
    );

    await waitFor(() => {
      expect(useAuthStore.getState().user?.fullName).toBe("Demo Member");
    });
    expect(meCalls).toBe(1);
    expect(useAuthStore.getState().accessToken).toBe("atk_profile");
    expect(useAuthStore.getState().status).toBe("authenticated");
    expectTokenOnlyInMemory("atk_profile");
  });
});
