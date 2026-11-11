import axios, { type AxiosError } from "axios";
import type { Schemas } from "@/lib/api/types";
import type { AuthFieldName } from "./model";

const AUTH_FIELDS = new Set<AuthFieldName>(["email", "password", "fullName", "phone"]);

export interface MappedAuthError {
  formKey: string | null;
  formValues?: { seconds: number };
  fields: Partial<Record<AuthFieldName, string>>;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null;
}

function readProblem(value: unknown): Schemas["Problem"] | null {
  if (!isRecord(value) || typeof value.code !== "string") {
    return null;
  }
  return value as Schemas["Problem"];
}

function matchField(field: string): AuthFieldName | null {
  const leaf = field.split(".").pop() ?? field;
  const name = leaf.replace(/\[\d+\]/g, "");
  if (AUTH_FIELDS.has(name as AuthFieldName)) {
    return name as AuthFieldName;
  }
  return null;
}

function fieldMessageKey(field: AuthFieldName): string {
  switch (field) {
    case "email":
      return "validation.email";
    case "password":
      return "validation.password";
    case "fullName":
      return "validation.fullName";
    case "phone":
      return "validation.phone";
  }
}

function retryAfterSeconds(error: AxiosError): number | null {
  const header = error.response?.headers?.["retry-after"];
  const raw = Array.isArray(header) ? header[0] : header;
  if (typeof raw !== "string" && typeof raw !== "number") {
    return null;
  }
  const seconds = Number(raw);
  if (!Number.isInteger(seconds) || seconds < 0) {
    return null;
  }
  return seconds;
}

export function mapAuthError(error: unknown): MappedAuthError {
  if (!axios.isAxiosError(error)) {
    return { formKey: "errors.generic", fields: {} };
  }
  const problem = readProblem(error.response?.data);
  const code = problem?.code;
  if (code === "RATE_LIMITED") {
    const seconds = retryAfterSeconds(error);
    if (seconds === null) {
      return { formKey: "errors.RATE_LIMITED_SOON", fields: {} };
    }
    return { formKey: "errors.RATE_LIMITED", formValues: { seconds }, fields: {} };
  }
  if (code === "EMAIL_TAKEN") {
    return { formKey: null, fields: { email: "errors.EMAIL_TAKEN" } };
  }
  if (code === "INVALID_CREDENTIALS") {
    return { formKey: "errors.INVALID_CREDENTIALS", fields: {} };
  }
  if (code === "VALIDATION_FAILED") {
    const fields: Partial<Record<AuthFieldName, string>> = {};
    for (const fieldError of problem?.fieldErrors ?? []) {
      const field = matchField(fieldError.field);
      if (field && !fields[field]) {
        fields[field] = fieldMessageKey(field);
      }
    }
    return {
      formKey: Object.keys(fields).length > 0 ? null : "errors.VALIDATION_FAILED",
      fields,
    };
  }
  return { formKey: "errors.generic", fields: {} };
}
