import { create } from "zustand";
import { createJSONStorage, persist } from "zustand/middleware";
import { setBookingTokenProvider } from "@/lib/api/authBridge";
import type { Schemas } from "@/lib/api/types";

export const BOOKING_SESSION_KEY = "cb_booking";

const BOOKING_ID_IN_URL = /\/bookings\/([^/?#]+)/;

export interface BookingDraft {
  showtimeId: number | null;
  selectedSeatIds: number[];
  quantities: Schemas["TicketQuantities"];
  bookingId: string | null;
  bookingToken: string | null;
  holdExpiresAt: string | null;
  snacks: Schemas["SnackLineInput"][];
  customer: Schemas["CustomerInput"] | null;
}

export interface HoldDraft {
  bookingId: string;
  bookingToken: string;
  holdExpiresAt: string;
}

export interface BookingFlowStore extends BookingDraft {
  setShowtimeId: (showtimeId: number | null) => void;
  setSelectedSeatIds: (seatIds: readonly number[]) => void;
  setQuantities: (quantities: Schemas["TicketQuantities"]) => void;
  setHold: (hold: HoldDraft) => void;
  setSnacks: (snacks: readonly Schemas["SnackLineInput"][]) => void;
  setCustomer: (customer: Schemas["CustomerInput"] | null) => void;
  releaseHold: () => void;
  clearExpired: () => void;
  finish: () => void;
  clear: () => void;
}

function blankDraft(): BookingDraft {
  return {
    showtimeId: null,
    selectedSeatIds: [],
    quantities: { adult: 0, student: 0, couple: 0 },
    bookingId: null,
    bookingToken: null,
    holdExpiresAt: null,
    snacks: [],
    customer: null,
  };
}

function copyCustomer(customer: Schemas["CustomerInput"] | null): Schemas["CustomerInput"] | null {
  if (customer === null) {
    return null;
  }
  return {
    fullName: customer.fullName,
    phone: customer.phone,
    email: customer.email,
  };
}

export function bookingTokenForUrl(url: string): string | null {
  const { bookingId, bookingToken } = useBookingStore.getState();
  if (bookingId === null || bookingToken === null || bookingToken === "") {
    return null;
  }
  const matched = BOOKING_ID_IN_URL.exec(url)?.[1];
  if (matched === undefined || matched === "lookup") {
    return null;
  }
  try {
    return decodeURIComponent(matched) === bookingId ? bookingToken : null;
  } catch {
    return null;
  }
}

export function registerBookingTokenProvider(): void {
  setBookingTokenProvider(bookingTokenForUrl);
}

export const useBookingStore = create<BookingFlowStore>()(
  persist(
    (set) => ({
      ...blankDraft(),
      setShowtimeId: (showtimeId) => set({ showtimeId }),
      setSelectedSeatIds: (seatIds) => set({ selectedSeatIds: [...seatIds] }),
      setQuantities: (quantities) =>
        set({
          quantities: {
            adult: quantities.adult,
            student: quantities.student,
            couple: quantities.couple,
          },
        }),
      setHold: ({ bookingId, bookingToken, holdExpiresAt }) =>
        set({ bookingId, bookingToken, holdExpiresAt }),
      setSnacks: (snacks) =>
        set({
          snacks: snacks.map((line) => ({ snackId: line.snackId, quantity: line.quantity })),
        }),
      setCustomer: (customer) => set({ customer: copyCustomer(customer) }),
      releaseHold: () =>
        set({
          bookingId: null,
          bookingToken: null,
          holdExpiresAt: null,
        }),
      clearExpired: () =>
        set((state) => ({
          ...blankDraft(),
          showtimeId: state.showtimeId,
          quantities: { ...state.quantities },
          customer: copyCustomer(state.customer),
        })),
      finish: () => set(blankDraft()),
      clear: () => set(blankDraft()),
    }),
    {
      name: BOOKING_SESSION_KEY,
      storage: createJSONStorage(() => sessionStorage),
      partialize: (state) => ({
        showtimeId: state.showtimeId,
        selectedSeatIds: state.selectedSeatIds,
        quantities: state.quantities,
        bookingId: state.bookingId,
        bookingToken: state.bookingToken,
        holdExpiresAt: state.holdExpiresAt,
        snacks: state.snacks,
        customer: state.customer,
      }),
    },
  ),
);

registerBookingTokenProvider();
