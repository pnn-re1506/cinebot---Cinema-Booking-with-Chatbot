import { http, HttpResponse, type HttpHandler } from "msw";
import type { Schemas } from "@/lib/api/types";

interface MockUser {
  id: number;
  email: string;
  password: string;
  fullName: string;
  phone: string;
  preferredLocale: Schemas["Locale"];
  role: Schemas["Role"];
  isVip: boolean;
  vipUntil: string | null;
}

interface RefreshRecord {
  token: string;
  userId: number;
  familyId: string;
  replacedBy: string | null;
  revoked: boolean;
}

const PHONE_PATTERN = /^(0|\+84)(3|5|7|8|9)[0-9]{8}$/;
const PASSWORD_POLICY = /^(?=.*\p{L})(?=.*\d).+$/u;
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const SEED_USERS: readonly MockUser[] = [
  {
    id: 1,
    email: "member@cinebot.demo",
    password: "Demo1234",
    fullName: "Demo Member",
    phone: "0900000001",
    preferredLocale: "vi",
    role: "CUSTOMER",
    isVip: false,
    vipUntil: null,
  },
  {
    id: 2,
    email: "vip@cinebot.demo",
    password: "Demo1234",
    fullName: "Demo VIP",
    phone: "0910000002",
    preferredLocale: "vi",
    role: "CUSTOMER",
    isVip: true,
    vipUntil: "2027-01-01T00:00:00.000Z",
  },
  {
    id: 3,
    email: "admin@cinebot.demo",
    password: "Demo1234",
    fullName: "Demo Admin",
    phone: "0980000003",
    preferredLocale: "vi",
    role: "ADMIN",
    isVip: false,
    vipUntil: null,
  },
];

let users: MockUser[] = SEED_USERS.map((user) => ({ ...user }));
let nextUserId = 4;
let tokenSeq = 1;
let refreshJar: string | null = null;
const refreshByToken = new Map<string, RefreshRecord>();
const accessByToken = new Map<string, number>();

function resetCollections(): void {
  users = SEED_USERS.map((user) => ({ ...user }));
  nextUserId = 4;
  tokenSeq = 1;
  refreshJar = null;
  refreshByToken.clear();
  accessByToken.clear();
}

/** Clears in-memory accounts and the mock refresh cookie between tests. */
export function resetAuthHandlers(): void {
  resetCollections();
}

function problem(
  status: number,
  code: Schemas["ErrorCode"],
  fieldErrors?: Schemas["FieldError"][],
  extraHeaders?: Record<string, string>,
): Response {
  const body: Schemas["Problem"] = {
    type: "about:blank",
    title:
      status === 400
        ? "Bad Request"
        : status === 401
          ? "Unauthorized"
          : status === 409
            ? "Conflict"
            : status === 429
              ? "Too Many Requests"
              : "Error",
    status,
    code,
    ...(fieldErrors && fieldErrors.length > 0 ? { fieldErrors } : {}),
  };
  return HttpResponse.json(body, {
    status,
    headers: {
      "Content-Type": "application/problem+json",
      ...extraHeaders,
    },
  });
}

function toMe(user: MockUser): Schemas["Me"] {
  return {
    id: user.id,
    email: user.email,
    fullName: user.fullName,
    phone: user.phone,
    preferredLocale: user.preferredLocale,
    role: user.role,
    isVip: user.isVip,
    vipUntil: user.vipUntil,
  };
}

function findByEmail(email: string): MockUser | undefined {
  const normalized = email.trim().toLowerCase();
  return users.find((user) => user.email.toLowerCase() === normalized);
}

function issueAccess(userId: number): string {
  const token = `atk_${userId}_${tokenSeq}`;
  tokenSeq += 1;
  accessByToken.set(token, userId);
  return token;
}

function issueRefresh(userId: number, familyId: string): string {
  const token = `rtk_${userId}_${tokenSeq}`;
  tokenSeq += 1;
  refreshByToken.set(token, {
    token,
    userId,
    familyId,
    replacedBy: null,
    revoked: false,
  });
  refreshJar = token;
  return token;
}

function revokeFamily(familyId: string): void {
  for (const record of refreshByToken.values()) {
    if (record.familyId === familyId) {
      record.revoked = true;
    }
  }
}

function cookieHeader(token: string, maxAge: number): string {
  return `cb_refresh=${token}; HttpOnly; Secure; SameSite=Strict; Path=/api/auth; Max-Age=${maxAge}`;
}

function authSuccess(user: MockUser, status: number, familyId: string): Response {
  const accessToken = issueAccess(user.id);
  const refreshToken = issueRefresh(user.id, familyId);
  const body: Schemas["AuthResponse"] = {
    accessToken,
    tokenType: "Bearer",
    expiresIn: 900,
    user: toMe(user),
  };
  return HttpResponse.json(body, {
    status,
    headers: {
      "Set-Cookie": cookieHeader(refreshToken, 604800),
    },
  });
}

function readCookie(request: Request, name: string): string | null {
  const header = request.headers.get("cookie");
  if (!header) {
    return null;
  }
  for (const part of header.split(";")) {
    const separator = part.indexOf("=");
    if (separator === -1) {
      continue;
    }
    const key = part.slice(0, separator).trim();
    if (key === name) {
      return decodeURIComponent(part.slice(separator + 1).trim());
    }
  }
  return null;
}

/**
 * Browsers store `cb_refresh` as an HttpOnly cookie. jsdom does not keep that
 * Set-Cookie, so the mock also remembers the latest cookie it issued and uses
 * it when the request has no Cookie header.
 */
function presentedRefreshToken(request: Request): string | null {
  if (request.headers.has("cookie")) {
    return readCookie(request, "cb_refresh");
  }
  return refreshJar;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

async function readBody(request: Request): Promise<Record<string, unknown> | null> {
  try {
    const body: unknown = await request.json();
    return isRecord(body) ? body : null;
  } catch {
    return null;
  }
}

function textField(body: Record<string, unknown> | null, key: string): string {
  const value = body?.[key];
  return typeof value === "string" ? value.trim() : "";
}

function validateLogin(body: Record<string, unknown> | null): Schemas["FieldError"][] {
  const errors: Schemas["FieldError"][] = [];
  const email = textField(body, "email");
  const password = typeof body?.password === "string" ? body.password : "";
  if (!email) {
    errors.push({ field: "email", code: "NotBlank" });
  } else if (email.length > 254 || !EMAIL_PATTERN.test(email)) {
    errors.push({ field: "email", code: "Email" });
  }
  if (!password) {
    errors.push({ field: "password", code: "NotBlank" });
  } else if (password.length > 72) {
    errors.push({ field: "password", code: "Size" });
  }
  return errors;
}

function validateRegister(body: Record<string, unknown> | null): Schemas["FieldError"][] {
  const errors: Schemas["FieldError"][] = [];
  const email = textField(body, "email");
  const password = typeof body?.password === "string" ? body.password : "";
  const fullName = textField(body, "fullName");
  const phone = textField(body, "phone");
  const locale = body?.preferredLocale;
  if (!email) {
    errors.push({ field: "email", code: "NotBlank" });
  } else if (email.length > 254 || !EMAIL_PATTERN.test(email)) {
    errors.push({ field: "email", code: "Email" });
  }
  if (!password) {
    errors.push({ field: "password", code: "NotBlank" });
  } else if (password.length < 8 || password.length > 72 || !PASSWORD_POLICY.test(password)) {
    errors.push({ field: "password", code: "Size" });
  }
  if (!fullName) {
    errors.push({ field: "fullName", code: "NotBlank" });
  } else if (fullName.length < 2 || fullName.length > 100) {
    errors.push({ field: "fullName", code: "Size" });
  }
  if (!phone) {
    errors.push({ field: "phone", code: "NotBlank" });
  } else if (!PHONE_PATTERN.test(phone)) {
    errors.push({ field: "phone", code: "Pattern" });
  }
  if (locale !== undefined && locale !== "vi" && locale !== "en") {
    errors.push({ field: "preferredLocale", code: "Pattern" });
  }
  return errors;
}

function bearerUser(request: Request): MockUser | undefined {
  const header = request.headers.get("authorization");
  if (!header?.startsWith("Bearer ")) {
    return undefined;
  }
  const userId = accessByToken.get(header.slice("Bearer ".length));
  if (userId === undefined) {
    return undefined;
  }
  return users.find((user) => user.id === userId);
}

function dropAccessTokens(userId: number): void {
  for (const [token, owner] of accessByToken) {
    if (owner === userId) {
      accessByToken.delete(token);
    }
  }
}

export const authHandlers: HttpHandler[] = [
  http.post("*/api/auth/register", async ({ request }) => {
    const body = await readBody(request);
    const fieldErrors = validateRegister(body);
    if (fieldErrors.length > 0) {
      return problem(400, "VALIDATION_FAILED", fieldErrors);
    }
    const email = textField(body, "email");
    if (findByEmail(email)) {
      return problem(409, "EMAIL_TAKEN");
    }
    const locale = body?.preferredLocale === "en" ? "en" : "vi";
    const user: MockUser = {
      id: nextUserId,
      email: email.toLowerCase(),
      password: typeof body?.password === "string" ? body.password : "",
      fullName: textField(body, "fullName"),
      phone: textField(body, "phone"),
      preferredLocale: locale,
      role: "CUSTOMER",
      isVip: false,
      vipUntil: null,
    };
    nextUserId += 1;
    users.push(user);
    return authSuccess(user, 201, `fam_${user.id}_${tokenSeq}`);
  }),

  http.post("*/api/auth/login", async ({ request }) => {
    const body = await readBody(request);
    const fieldErrors = validateLogin(body);
    if (fieldErrors.length > 0) {
      return problem(400, "VALIDATION_FAILED", fieldErrors);
    }
    const user = findByEmail(textField(body, "email"));
    const password = typeof body?.password === "string" ? body.password : "";
    if (!user || user.password !== password) {
      return problem(401, "INVALID_CREDENTIALS");
    }
    return authSuccess(user, 200, `fam_${user.id}_${tokenSeq}`);
  }),

  http.post("*/api/auth/refresh", ({ request }) => {
    const token = presentedRefreshToken(request);
    const record = token ? refreshByToken.get(token) : undefined;
    if (!token || !record) {
      return problem(401, "UNAUTHENTICATED");
    }
    if (record.revoked || record.replacedBy) {
      revokeFamily(record.familyId);
      refreshJar = null;
      return problem(401, "TOKEN_REUSED");
    }
    const user = users.find((candidate) => candidate.id === record.userId);
    if (!user) {
      return problem(401, "UNAUTHENTICATED");
    }
    const next = issueRefresh(user.id, record.familyId);
    record.replacedBy = next;
    const accessToken = issueAccess(user.id);
    const body: Schemas["AuthResponse"] = {
      accessToken,
      tokenType: "Bearer",
      expiresIn: 900,
      user: toMe(user),
    };
    return HttpResponse.json(body, {
      status: 200,
      headers: { "Set-Cookie": cookieHeader(next, 604800) },
    });
  }),

  http.post("*/api/auth/logout", ({ request }) => {
    const token = presentedRefreshToken(request);
    const record = token ? refreshByToken.get(token) : undefined;
    if (record) {
      revokeFamily(record.familyId);
      dropAccessTokens(record.userId);
    }
    refreshJar = null;
    return new HttpResponse(null, {
      status: 204,
      headers: {
        "Set-Cookie": "cb_refresh=; HttpOnly; Secure; SameSite=Strict; Path=/api/auth; Max-Age=0",
      },
    });
  }),

  http.get("*/api/me", ({ request }) => {
    const user = bearerUser(request);
    if (!user) {
      return problem(401, "UNAUTHENTICATED");
    }
    return HttpResponse.json(toMe(user));
  }),
];
