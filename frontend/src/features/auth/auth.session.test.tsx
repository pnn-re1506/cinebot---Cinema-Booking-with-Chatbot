import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it, vi } from "vitest";
import i18n from "@/i18n";
import { api } from "@/lib/api/client";
import { resetAuthHandlers } from "@/mocks/handlers/auth";
import { server } from "@/mocks/server";
import { installAuthBridge, resetAuthForTests } from "./session";
import { useAuthStore } from "./store";

const member = {
  id: 1,
  email: "member@cinebot.demo",
  fullName: "Demo Member",
  phone: "0900000001",
  preferredLocale: "vi" as const,
  role: "CUSTOMER" as const,
  isVip: false,
  vipUntil: null,
};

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

describe("auth refresh through the API client", () => {
  beforeEach(async () => {
    resetAuthHandlers();
    resetAuthForTests();
    installAuthBridge();
    await i18n.changeLanguage("en");
    useAuthStore.setState({
      status: "authenticated",
      accessToken: "stale-token",
      user: {
        id: member.id,
        email: member.email,
        fullName: member.fullName,
        role: member.role,
      },
    });
  });

  it("runs one refresh for concurrent 401 responses and retries with the new token", async () => {
    let release = (): void => undefined;
    const gate = new Promise<void>((resolve) => {
      release = resolve;
    });
    let refreshes = 0;
    let hits = 0;
    server.use(
      http.post("*/api/auth/refresh", async () => {
        refreshes += 1;
        await gate;
        return HttpResponse.json({
          accessToken: "fresh-token",
          tokenType: "Bearer",
          expiresIn: 900,
          user: member,
        });
      }),
      http.get("*/api/secure-profile", ({ request }) => {
        hits += 1;
        if (request.headers.get("authorization") === "Bearer fresh-token") {
          return HttpResponse.json({ ok: true });
        }
        return new HttpResponse(null, { status: 401 });
      }),
    );

    const pending = Promise.all([api.get("/secure-profile"), api.get("/secure-profile")]);
    await vi.waitFor(() => {
      expect(hits).toBe(2);
      expect(refreshes).toBe(1);
    });
    release();

    const [first, second] = await pending;
    expect(first.data).toEqual({ ok: true });
    expect(second.data).toEqual({ ok: true });
    expect(refreshes).toBe(1);
    expect(hits).toBe(4);
    expect(useAuthStore.getState().accessToken).toBe("fresh-token");
    expect(useAuthStore.getState().status).toBe("authenticated");
    expect(storageText(localStorage)).not.toContain("fresh-token");
    expect(storageText(sessionStorage)).not.toContain("fresh-token");
    expect(storageText(localStorage)).not.toContain("stale-token");
    expect(storageText(sessionStorage)).not.toContain("stale-token");
  });

  it("clears the session when refresh fails", async () => {
    let release = (): void => undefined;
    const gate = new Promise<void>((resolve) => {
      release = resolve;
    });
    let refreshes = 0;
    server.use(
      http.post("*/api/auth/refresh", async () => {
        refreshes += 1;
        await gate;
        return HttpResponse.json(
          { type: "about:blank", title: "Unauthorized", status: 401, code: "UNAUTHENTICATED" },
          { status: 401, headers: { "Content-Type": "application/problem+json" } },
        );
      }),
      http.get("*/api/secure-profile", () => new HttpResponse(null, { status: 401 })),
    );

    const pending = Promise.allSettled([api.get("/secure-profile"), api.get("/secure-profile")]);
    await vi.waitFor(() => {
      expect(refreshes).toBe(1);
    });
    release();
    const results = await pending;

    expect(results.map((result) => result.status)).toEqual(["rejected", "rejected"]);
    expect(refreshes).toBe(1);
    expect(useAuthStore.getState()).toMatchObject({
      status: "anonymous",
      accessToken: null,
      user: null,
    });
  });
});
