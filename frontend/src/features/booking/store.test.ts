import { beforeEach, describe, expect, it } from "vitest";
import { getBookingToken } from "@/lib/api/authBridge";
import { BOOKING_SESSION_KEY, registerBookingTokenProvider, useBookingStore } from "./store";

const BOOKING_ID = "11111111-1111-4111-8111-111111111111";
const OTHER_BOOKING_ID = "22222222-2222-4222-8222-222222222222";
const TOKEN = "booking-token-session-only";

describe("booking flow store", () => {
  beforeEach(async () => {
    sessionStorage.removeItem(BOOKING_SESSION_KEY);
    await useBookingStore.persist.rehydrate();
    useBookingStore.getState().clear();
    registerBookingTokenProvider();
  });

  it("persists the draft in sessionStorage and keeps the booking token out of localStorage", async () => {
    const store = useBookingStore.getState();
    store.setShowtimeId(42);
    store.setSelectedSeatIds([7, 8]);
    store.setQuantities({ adult: 1, student: 1, couple: 0 });
    store.setHold({
      bookingId: BOOKING_ID,
      bookingToken: TOKEN,
      holdExpiresAt: "2026-11-11T12:10:00.000Z",
    });
    store.setSnacks([{ snackId: 3, quantity: 2 }]);
    store.setCustomer({
      fullName: "Lan Nguyen",
      phone: "0901234567",
      email: "lan@example.com",
    });

    const saved = sessionStorage.getItem(BOOKING_SESSION_KEY);
    expect(saved).toContain(TOKEN);
    expect(saved).toContain(BOOKING_ID);
    expect(localStorage.getItem(BOOKING_SESSION_KEY)).toBeNull();
    for (let index = 0; index < localStorage.length; index += 1) {
      const key = localStorage.key(index);
      expect(key).not.toBe(BOOKING_SESSION_KEY);
      if (key !== null) {
        expect(localStorage.getItem(key)).not.toContain(TOKEN);
      }
    }

    useBookingStore.getState().clear();
    expect(useBookingStore.getState().bookingToken).toBeNull();

    if (saved === null) {
      throw new Error("missing session draft");
    }
    sessionStorage.setItem(BOOKING_SESSION_KEY, saved);
    await useBookingStore.persist.rehydrate();

    const restored = useBookingStore.getState();
    expect(restored.showtimeId).toBe(42);
    expect(restored.selectedSeatIds).toEqual([7, 8]);
    expect(restored.quantities).toEqual({ adult: 1, student: 1, couple: 0 });
    expect(restored.bookingId).toBe(BOOKING_ID);
    expect(restored.bookingToken).toBe(TOKEN);
    expect(restored.holdExpiresAt).toBe("2026-11-11T12:10:00.000Z");
    expect(restored.snacks).toEqual([{ snackId: 3, quantity: 2 }]);
    expect(restored.customer).toEqual({
      fullName: "Lan Nguyen",
      phone: "0901234567",
      email: "lan@example.com",
    });
  });

  it("clears the hold on release, the held seats on expiry, and the whole draft when finished", () => {
    const store = useBookingStore.getState();
    store.setShowtimeId(42);
    store.setQuantities({ adult: 2, student: 0, couple: 0 });
    store.setSelectedSeatIds([4, 5]);
    store.setHold({
      bookingId: BOOKING_ID,
      bookingToken: TOKEN,
      holdExpiresAt: "2026-11-11T12:10:00.000Z",
    });
    store.setSnacks([{ snackId: 1, quantity: 1 }]);
    store.setCustomer({
      fullName: "Lan Nguyen",
      phone: "0901234567",
      email: "lan@example.com",
    });

    useBookingStore.getState().releaseHold();
    expect(useBookingStore.getState()).toMatchObject({
      showtimeId: 42,
      selectedSeatIds: [4, 5],
      bookingId: null,
      bookingToken: null,
      holdExpiresAt: null,
      snacks: [{ snackId: 1, quantity: 1 }],
    });

    useBookingStore.getState().setHold({
      bookingId: BOOKING_ID,
      bookingToken: TOKEN,
      holdExpiresAt: "2026-11-11T12:10:00.000Z",
    });
    useBookingStore.getState().clearExpired();
    expect(useBookingStore.getState()).toMatchObject({
      showtimeId: 42,
      quantities: { adult: 2, student: 0, couple: 0 },
      selectedSeatIds: [],
      bookingId: null,
      bookingToken: null,
      holdExpiresAt: null,
      snacks: [],
      customer: {
        fullName: "Lan Nguyen",
        phone: "0901234567",
        email: "lan@example.com",
      },
    });

    useBookingStore.getState().finish();
    expect(useBookingStore.getState()).toMatchObject({
      showtimeId: null,
      selectedSeatIds: [],
      quantities: { adult: 0, student: 0, couple: 0 },
      bookingId: null,
      bookingToken: null,
      holdExpiresAt: null,
      snacks: [],
      customer: null,
    });
    expect(sessionStorage.getItem(BOOKING_SESSION_KEY)).not.toContain(TOKEN);
  });

  it("sends the booking token only for URLs of the current booking", () => {
    useBookingStore.getState().setHold({
      bookingId: BOOKING_ID,
      bookingToken: TOKEN,
      holdExpiresAt: "2026-11-11T12:10:00.000Z",
    });

    expect(getBookingToken(`/api/bookings/${BOOKING_ID}`)).toBe(TOKEN);
    expect(getBookingToken(`/api/bookings/${BOOKING_ID}/snacks`)).toBe(TOKEN);
    expect(getBookingToken(`/bookings/${BOOKING_ID}`)).toBe(TOKEN);
    expect(getBookingToken(`/api/bookings/${BOOKING_ID}extra`)).toBeNull();
    expect(getBookingToken(`/api/bookings/${OTHER_BOOKING_ID}`)).toBeNull();
    expect(getBookingToken("/api/bookings/lookup")).toBeNull();
    expect(getBookingToken("/api/bookings")).toBeNull();
    expect(getBookingToken("/api/movies")).toBeNull();
    expect(getBookingToken("/api/payments/mock/7")).toBeNull();

    useBookingStore.getState().clear();
    expect(getBookingToken(`/api/bookings/${BOOKING_ID}`)).toBeNull();
  });

  it("copies seat ids so a later push does not change the draft", () => {
    const seatIds = [1, 2];
    useBookingStore.getState().setSelectedSeatIds(seatIds);
    seatIds.push(3);
    expect(useBookingStore.getState().selectedSeatIds).toEqual([1, 2]);
  });
});
