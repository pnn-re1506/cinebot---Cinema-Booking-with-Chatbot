import { AxiosError, AxiosHeaders } from "axios";
import { describe, expect, it } from "vitest";
import { mapApiError } from "./errors";

function httpError(status: number, data: unknown, headers?: Record<string, string>): AxiosError {
  return new AxiosError("request failed", "ERR_BAD_REQUEST", undefined, undefined, {
    data,
    status,
    statusText: "error",
    headers: new AxiosHeaders(headers),
    config: { headers: new AxiosHeaders() },
  });
}

describe("mapApiError", () => {
  it("maps a ProblemDetail with field errors", () => {
    const error = httpError(400, {
      type: "about:blank",
      title: "Validation failed",
      status: 400,
      code: "VALIDATION_FAILED",
      detail: "phone failed Pattern",
      fieldErrors: [
        { field: "phone", code: "Pattern" },
        { field: "email", code: "Email" },
        { field: 4, code: "Nope" },
      ],
    });

    expect(mapApiError(error)).toEqual({
      code: "VALIDATION_FAILED",
      i18nKey: "errors:VALIDATION_FAILED",
      fieldErrors: [
        { field: "phone", code: "Pattern" },
        { field: "email", code: "Email" },
      ],
      seatIds: [],
    });
  });

  it("maps seat ids from an orphan-seat problem", () => {
    const error = httpError(422, {
      type: "about:blank",
      title: "Orphan seat",
      status: 422,
      code: "ORPHAN_SEAT",
      seatIds: [56, "x", 58.5, 57],
    });

    expect(mapApiError(error)).toEqual({
      code: "ORPHAN_SEAT",
      i18nKey: "errors:ORPHAN_SEAT",
      fieldErrors: [],
      seatIds: [56, 57],
    });
  });

  it("reads Retry-After seconds from a 429 response", () => {
    const error = httpError(
      429,
      {
        type: "about:blank",
        title: "Rate limited",
        status: 429,
        code: "RATE_LIMITED",
      },
      { "Retry-After": "12" },
    );

    expect(mapApiError(error)).toEqual({
      code: "RATE_LIMITED",
      i18nKey: "errors:RATE_LIMITED",
      fieldErrors: [],
      seatIds: [],
      retryAfterSeconds: 12,
    });
  });

  it("maps a network error to the internal-error key", () => {
    const error = new AxiosError("Network Error", "ERR_NETWORK");

    expect(mapApiError(error)).toEqual({
      code: "INTERNAL_ERROR",
      i18nKey: "errors:INTERNAL_ERROR",
      fieldErrors: [],
      seatIds: [],
    });
  });

  it("maps an unknown problem code and a non-HTTP error to the internal-error key", () => {
    const unknown = httpError(500, {
      type: "about:blank",
      title: "Nope",
      status: 500,
      code: "NOT_A_REAL_CODE",
    });

    expect(mapApiError(unknown).i18nKey).toBe("errors:INTERNAL_ERROR");
    expect(mapApiError(unknown).code).toBe("INTERNAL_ERROR");
    expect(mapApiError(new Error("boom"))).toMatchObject({
      code: "INTERNAL_ERROR",
      i18nKey: "errors:INTERNAL_ERROR",
      fieldErrors: [],
      seatIds: [],
    });
  });
});
