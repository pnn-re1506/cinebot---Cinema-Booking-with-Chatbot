import { useEffect, useState } from "react";

export interface Countdown {
  remainingSeconds: number;
  expired: boolean;
}

export function countdownFrom(
  expiresAt: string | null,
  nowMs: number,
  serverOffsetMs = 0,
): Countdown {
  if (expiresAt === null) {
    return { remainingSeconds: 0, expired: true };
  }
  const expiryMs = Date.parse(expiresAt);
  if (Number.isNaN(expiryMs)) {
    return { remainingSeconds: 0, expired: true };
  }
  const remainingMs = expiryMs - (nowMs + serverOffsetMs);
  if (remainingMs <= 0) {
    return { remainingSeconds: 0, expired: true };
  }
  return { remainingSeconds: Math.ceil(remainingMs / 1000), expired: false };
}

export function useCountdown(expiresAt: string | null, serverOffsetMs = 0): Countdown {
  const [nowMs, setNowMs] = useState(() => Date.now());

  useEffect(() => {
    if (countdownFrom(expiresAt, Date.now(), serverOffsetMs).expired) {
      return undefined;
    }
    const id = window.setInterval(() => {
      const nextNow = Date.now();
      setNowMs(nextNow);
      if (countdownFrom(expiresAt, nextNow, serverOffsetMs).expired) {
        window.clearInterval(id);
      }
    }, 1000);
    return () => {
      window.clearInterval(id);
    };
  }, [expiresAt, serverOffsetMs]);

  return countdownFrom(expiresAt, nowMs, serverOffsetMs);
}
