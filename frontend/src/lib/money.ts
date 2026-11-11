export type MoneyLocale = "vi" | "en";

const THOUSANDS_SEPARATOR: Record<MoneyLocale, "."> = {
  vi: ".",
  en: ".",
};

export interface SnackDisplayInput {
  code: string;
  unitPrice: number;
  quantity: number;
}

export interface SnackLineDisplay {
  code: string;
  discountPct: number;
  discountedUnitPrice: number;
  lineTotal: number;
}

export interface BookingMoneyDisplay {
  snackLines: SnackLineDisplay[];
  snackSubtotal: number;
  snackDiscount: number;
  total: number;
}

function groupThousands(digits: string, separator: string): string {
  let grouped = "";
  for (let index = 0; index < digits.length; index += 1) {
    if (index > 0 && (digits.length - index) % 3 === 0) {
      grouped += separator;
    }
    grouped += digits.charAt(index);
  }
  return grouped;
}

export function formatVnd(amount: number, locale: MoneyLocale): string {
  const vnd = Math.trunc(amount);
  const digits = Math.abs(vnd).toString();
  const grouped = groupThousands(digits, THOUSANDS_SEPARATOR[locale]);
  return `${vnd < 0 ? "-" : ""}${grouped} ₫`;
}

export function discountedSnackUnitPrice(unitPrice: number, discountPct: number): number {
  const price = Math.trunc(unitPrice);
  const payablePct = 100 - Math.trunc(discountPct);
  // Integer division from pricing-cases.json: floor(price * (100 - pct) / 100000) * 1000.
  const discountedThousands = (BigInt(price) * BigInt(payablePct)) / 100_000n;
  return Number(discountedThousands) * 1_000;
}

export function displayBookingTotals(
  ticketSubtotal: number,
  snacks: readonly SnackDisplayInput[],
  snackDiscountPct: number,
): BookingMoneyDisplay {
  const discountPct = Math.trunc(snackDiscountPct);
  const snackLines: SnackLineDisplay[] = [];
  let snackSubtotal = 0;
  let discountedSubtotal = 0;

  for (const snack of snacks) {
    const quantity = Math.trunc(snack.quantity);
    const unitPrice = Math.trunc(snack.unitPrice);
    const discountedUnitPrice = discountedSnackUnitPrice(unitPrice, discountPct);
    const lineTotal = discountedUnitPrice * quantity;
    snackLines.push({
      code: snack.code,
      discountPct,
      discountedUnitPrice,
      lineTotal,
    });
    snackSubtotal += unitPrice * quantity;
    discountedSubtotal += lineTotal;
  }

  const snackDiscount = snackSubtotal - discountedSubtotal;
  return {
    snackLines,
    snackSubtotal,
    snackDiscount,
    total: Math.trunc(ticketSubtotal) + snackSubtotal - snackDiscount,
  };
}
