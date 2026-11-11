import { renderHook, act } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useCountdown } from "./useCountdown";

const START = new Date("2026-11-11T12:00:00.000Z");

describe("useCountdown", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    vi.setSystemTime(START);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("counts down once per second until the expiry instant", () => {
    const { result } = renderHook(() => useCountdown("2026-11-11T12:00:10.000Z"));

    expect(result.current).toEqual({ remainingSeconds: 10, expired: false });

    act(() => {
      vi.advanceTimersByTime(500);
    });
    expect(result.current).toEqual({ remainingSeconds: 10, expired: false });

    act(() => {
      vi.advanceTimersByTime(500);
    });
    expect(result.current).toEqual({ remainingSeconds: 9, expired: false });

    act(() => {
      vi.advanceTimersByTime(9_000);
    });
    expect(result.current).toEqual({ remainingSeconds: 0, expired: true });
  });

  it("subtracts a server-ahead offset from the client clock", () => {
    const { result } = renderHook(() => useCountdown("2026-11-11T12:00:10.000Z", 2_000));

    expect(result.current).toEqual({ remainingSeconds: 8, expired: false });
  });

  it("rounds a partial second up and reports an already past instant as expired", () => {
    const partial = renderHook(() => useCountdown("2026-11-11T12:00:00.400Z"));
    expect(partial.result.current).toEqual({ remainingSeconds: 1, expired: false });

    const past = renderHook(() => useCountdown("2026-11-11T11:59:59.000Z"));
    expect(past.result.current).toEqual({ remainingSeconds: 0, expired: true });
  });

  it("clears the interval on unmount", () => {
    const clear = vi.spyOn(window, "clearInterval");
    const { unmount } = renderHook(() => useCountdown("2026-11-11T12:00:10.000Z"));

    unmount();

    expect(clear).toHaveBeenCalled();
    clear.mockRestore();
  });
});
