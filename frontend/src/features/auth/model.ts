import type { Schemas } from "@/lib/api/types";

export type AuthStatus = "idle" | "loading" | "authenticated" | "anonymous";

export type AuthTab = "login" | "register";

export type AuthFieldName = "email" | "password" | "fullName" | "phone";

/** Identity kept in memory. The full profile stays on GET /api/me. */
export interface AuthUser {
  id: number;
  email: string;
  fullName: string;
  role: Schemas["Role"];
}

const ROLES = new Set<Schemas["Role"]>(["CUSTOMER", "STAFF", "ADMIN"]);

export function toAuthUser(profile: Schemas["Me"]): AuthUser {
  return {
    id: profile.id,
    email: profile.email,
    fullName: profile.fullName,
    role: profile.role,
  };
}

export function readProfile(value: unknown): Schemas["Me"] | null {
  if (!value || typeof value !== "object") {
    return null;
  }
  const profile = value as Partial<Schemas["Me"]>;
  if (typeof profile.id !== "number" || !Number.isFinite(profile.id)) {
    return null;
  }
  if (typeof profile.email !== "string" || typeof profile.fullName !== "string") {
    return null;
  }
  if (typeof profile.role !== "string" || !ROLES.has(profile.role)) {
    return null;
  }
  return profile as Schemas["Me"];
}

/** Same-origin path only, so a return target cannot leave the app. */
export function sanitizeInternalPath(value: string | null | undefined): string | null {
  if (!value) {
    return null;
  }
  if (!value.startsWith("/") || value.startsWith("//") || value.startsWith("/\\")) {
    return null;
  }
  if (value.includes("://") || value.includes("\\")) {
    return null;
  }
  return value;
}

export function sanitizeAdminReturnTo(value: string | null | undefined): string {
  const path = sanitizeInternalPath(value);
  if (!path) {
    return "/admin";
  }
  const pathname = path.split("?")[0] ?? path;
  if (pathname === "/admin/login" || pathname.startsWith("/admin/login/")) {
    return "/admin";
  }
  if (pathname !== "/admin" && !pathname.startsWith("/admin/")) {
    return "/admin";
  }
  return path;
}

export function isAdminArea(pathname: string): boolean {
  if (pathname === "/admin/login" || pathname.startsWith("/admin/login/")) {
    return false;
  }
  return pathname === "/admin" || pathname.startsWith("/admin/");
}
