import type { QueryClient } from "@tanstack/react-query";
import i18n from "@/i18n";
import { api } from "@/lib/api/client";
import { setAccessTokenProvider, setRefreshHandler } from "@/lib/api/authBridge";
import type { Schemas } from "@/lib/api/types";
import { readProfile, sanitizeInternalPath } from "./model";
import { clearUserScopedQueries } from "./queries";
import type { LoginValues, RegisterValues } from "./schemas";
import { closeAuthModal, initialAuthState, useAuthStore } from "./store";

type AuthNavigator = (to: string) => void;

let sessionEpoch = 0;
let refreshInFlight: Promise<string | null> | null = null;
let bootstrapTask: Promise<void> | null = null;
let navigator: AuthNavigator | null = null;
let authQueryClient: QueryClient | null = null;

function currentLocale(): Schemas["Locale"] {
  return (i18n.resolvedLanguage ?? i18n.language ?? "vi").toLowerCase().startsWith("en") ? "en" : "vi";
}

export function setAuthNavigator(next: AuthNavigator | null): void {
  navigator = next;
}

export function setAuthQueryClient(client: QueryClient | null): void {
  authQueryClient = client;
}

export function followReturnTo(returnTo: string | null): void {
  const path = sanitizeInternalPath(returnTo);
  if (!path) {
    return;
  }
  if (navigator) {
    navigator(path);
    return;
  }
  void import("@/app/router").then(({ router }) => {
    void router.navigate(path);
  });
}

async function performRefresh(): Promise<string | null> {
  const epoch = sessionEpoch;
  try {
    const response = await api.post<Schemas["AuthResponse"]>("/auth/refresh");
    if (epoch !== sessionEpoch) {
      return useAuthStore.getState().accessToken;
    }
    const token = response.data.accessToken;
    const profile = readProfile(response.data.user);
    if (profile) {
      useAuthStore.getState().applySession(token, profile);
    } else {
      useAuthStore.getState().rememberAccessToken(token);
    }
    return token;
  } catch {
    if (epoch === sessionEpoch) {
      useAuthStore.getState().clearSession();
    }
    return null;
  }
}

/** Single-flight refresh shared by bootstrap and the API client's 401 retry. */
export function refreshAccessToken(): Promise<string | null> {
  if (!refreshInFlight) {
    refreshInFlight = performRefresh().finally(() => {
      refreshInFlight = null;
    });
  }
  return refreshInFlight;
}

async function loadProfile(token: string): Promise<void> {
  const epoch = sessionEpoch;
  try {
    const response = await api.get<Schemas["Me"]>("/me");
    if (epoch !== sessionEpoch) {
      return;
    }
    const profile = readProfile(response.data);
    if (!profile) {
      useAuthStore.getState().clearSession();
      return;
    }
    useAuthStore.getState().applySession(token, profile);
  } catch {
    if (epoch === sessionEpoch && !useAuthStore.getState().user) {
      useAuthStore.getState().clearSession();
    }
  }
}

async function runBootstrap(): Promise<void> {
  const token = await refreshAccessToken();
  if (!token) {
    return;
  }
  if (useAuthStore.getState().user) {
    return;
  }
  await loadProfile(token);
}

/**
 * One refresh on startup. A second call (Strict Mode remount) reuses the same attempt.
 * Children render immediately; guards read `status` and wait while it is `loading`.
 */
export function beginBootstrap(): void {
  if (bootstrapTask) {
    return;
  }
  const status = useAuthStore.getState().status;
  if (status === "authenticated" || status === "anonymous") {
    return;
  }
  if (status === "idle") {
    useAuthStore.setState({ status: "loading" });
  }
  bootstrapTask = runBootstrap();
}

export function installAuthBridge(): void {
  setAccessTokenProvider(() => useAuthStore.getState().accessToken);
  setRefreshHandler(() => refreshAccessToken());
}

export async function login(values: LoginValues): Promise<Schemas["Me"]> {
  const response = await api.post<Schemas["AuthResponse"]>("/auth/login", {
    email: values.email,
    password: values.password,
  } satisfies Schemas["LoginRequest"]);
  const profile = readProfile(response.data.user);
  if (!profile) {
    throw new Error("Auth response is missing a profile");
  }
  sessionEpoch += 1;
  useAuthStore.getState().applySession(response.data.accessToken, profile);
  return profile;
}

export async function register(values: RegisterValues): Promise<Schemas["Me"]> {
  const response = await api.post<Schemas["AuthResponse"]>("/auth/register", {
    email: values.email,
    password: values.password,
    fullName: values.fullName,
    phone: values.phone,
    preferredLocale: currentLocale(),
  } satisfies Schemas["RegisterRequest"]);
  const profile = readProfile(response.data.user);
  if (!profile) {
    throw new Error("Auth response is missing a profile");
  }
  sessionEpoch += 1;
  useAuthStore.getState().applySession(response.data.accessToken, profile);
  return profile;
}

export async function logout(): Promise<void> {
  try {
    await api.post("/auth/logout");
  } catch {
    // The local session still ends when the server cannot be reached.
  }
  sessionEpoch += 1;
  useAuthStore.getState().clearSession();
  closeAuthModal();
  const client = authQueryClient;
  if (client) {
    await clearUserScopedQueries(client);
  }
}

export function resetAuthForTests(): void {
  sessionEpoch += 1;
  refreshInFlight = null;
  bootstrapTask = null;
  navigator = null;
  authQueryClient = null;
  useAuthStore.setState(initialAuthState);
}
