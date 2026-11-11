import axios, { type AxiosError } from "axios";
import { ERROR_CODES } from "@/lib/api/errorCodes";
import type { Schemas } from "@/lib/api/types";

const KNOWN_CODES: ReadonlySet<string> = new Set(ERROR_CODES);

export interface MappedApiError {
  code: Schemas["ErrorCode"];
  i18nKey: `errors:${Schemas["ErrorCode"]}`;
  fieldErrors: Schemas["FieldError"][];
  seatIds: number[];
  retryAfterSeconds?: number;
}

function isErrorCode(value: unknown): value is Schemas["ErrorCode"] {
  return typeof value === "string" && KNOWN_CODES.has(value);
}

function isFieldError(value: unknown): value is Schemas["FieldError"] {
  if (typeof value !== "object" || value === null) {
    return false;
  }
  const candidate = value as { field?: unknown; code?: unknown };
  return typeof candidate.field === "string" && typeof candidate.code === "string";
}

function isSeatId(value: unknown): value is number {
  return typeof value === "number" && Number.isInteger(value);
}

function readProblem(data: unknown): {
  code: Schemas["ErrorCode"];
  fieldErrors: Schemas["FieldError"][];
  seatIds: number[];
} | null {
  if (typeof data !== "object" || data === null) {
    return null;
  }
  const body = data as { code?: unknown; fieldErrors?: unknown; seatIds?: unknown };
  if (!isErrorCode(body.code)) {
    return null;
  }
  const fieldErrors = Array.isArray(body.fieldErrors) ? body.fieldErrors.filter(isFieldError) : [];
  const seatIds = Array.isArray(body.seatIds) ? body.seatIds.filter(isSeatId) : [];
  return { code: body.code, fieldErrors, seatIds };
}

function headerValue(error: AxiosError, name: string): unknown {
  const headers = error.response?.headers;
  if (headers === undefined || typeof headers.get !== "function") {
    return undefined;
  }
  return headers.get(name);
}

function readRetryAfterSeconds(error: AxiosError): number | undefined {
  const raw = headerValue(error, "Retry-After");
  const value = Array.isArray(raw) ? raw[0] : raw;
  if (typeof value === "number" && Number.isInteger(value) && value >= 0) {
    return value;
  }
  if (typeof value !== "string" || !/^\d+$/.test(value.trim())) {
    return undefined;
  }
  return Number(value.trim());
}

function internalError(): MappedApiError {
  return {
    code: "INTERNAL_ERROR",
    i18nKey: "errors:INTERNAL_ERROR",
    fieldErrors: [],
    seatIds: [],
  };
}

function errorKey(code: Schemas["ErrorCode"]): `errors:${Schemas["ErrorCode"]}` {
  return `errors:${code}`;
}

export function mapApiError(error: unknown): MappedApiError {
  if (!axios.isAxiosError(error) || error.response === undefined) {
    return internalError();
  }

  const problem = readProblem(error.response.data);
  const mapped: MappedApiError = problem
    ? {
        code: problem.code,
        i18nKey: errorKey(problem.code),
        fieldErrors: problem.fieldErrors,
        seatIds: problem.seatIds,
      }
    : internalError();

  if (error.response.status === 429) {
    const retryAfterSeconds = readRetryAfterSeconds(error);
    if (retryAfterSeconds !== undefined) {
      mapped.retryAfterSeconds = retryAfterSeconds;
    }
  }

  return mapped;
}
