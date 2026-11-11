import axios from "axios";
import type { Schemas } from "@/lib/api/types";

const CATALOG_CODES = ["NOT_FOUND", "VALIDATION_FAILED", "INTERNAL_ERROR"] as const;

type CatalogErrorCode = (typeof CATALOG_CODES)[number];

function isCatalogErrorCode(code: string): code is CatalogErrorCode {
  return CATALOG_CODES.some((item) => item === code);
}

export function problemCode(error: unknown): Schemas["ErrorCode"] | undefined {
  if (!axios.isAxiosError(error)) {
    return undefined;
  }
  const data: unknown = error.response?.data;
  if (typeof data !== "object" || data === null || !("code" in data)) {
    return undefined;
  }
  const code = data.code;
  return typeof code === "string" ? (code as Schemas["ErrorCode"]) : undefined;
}

export function isNotFound(error: unknown): boolean {
  if (problemCode(error) === "NOT_FOUND") {
    return true;
  }
  return axios.isAxiosError(error) && error.response?.status === 404;
}

export function catalogErrorKey(error: unknown): string {
  const code = problemCode(error);
  if (code && isCatalogErrorCode(code)) {
    return `errorCodes.${code}`;
  }
  return "errorCodes.fallback";
}
