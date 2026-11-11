export interface OrphanRow {
  label: string;
  type: string;
  state: string;
}

export interface OrphanSeat {
  row: string;
  seat: number;
}

export interface OrphanRuleResult {
  valid: boolean;
  orphanSeats: OrphanSeat[];
}

function isAvailable(symbol: string): boolean {
  return symbol === "_" || symbol === "S";
}

function symbolAt(state: string, index: number): string | undefined {
  if (index < 0 || index >= state.length) {
    return undefined;
  }
  return state.charAt(index);
}

function exceptionAllows(state: string, index: number): boolean {
  let start = index;
  while (start > 0) {
    const previous = symbolAt(state, start - 1);
    if (previous === undefined || !isAvailable(previous)) {
      break;
    }
    start -= 1;
  }

  let end = index;
  while (end + 1 < state.length) {
    const next = symbolAt(state, end + 1);
    if (next === undefined || !isAvailable(next)) {
      break;
    }
    end += 1;
  }

  let selected = 0;
  let min = end;
  let max = start;
  for (let cursor = start; cursor <= end; cursor += 1) {
    if (symbolAt(state, cursor) === "S") {
      selected += 1;
      if (cursor < min) {
        min = cursor;
      }
      if (cursor > max) {
        max = cursor;
      }
    }
  }

  const runLength = end - start + 1;
  if (selected !== runLength - 1) {
    return false;
  }
  if (selected === 0) {
    return true;
  }
  return max - min + 1 === selected;
}

function blockingSeats(row: string, state: string): OrphanSeat[] {
  const seats: OrphanSeat[] = [];
  for (let index = 0; index < state.length; index += 1) {
    if (symbolAt(state, index) !== "_") {
      continue;
    }
    const left = symbolAt(state, index - 1);
    const right = symbolAt(state, index + 1);
    if (left === "_" || right === "_") {
      continue;
    }
    if (left !== "S" && right !== "S") {
      continue;
    }
    if (exceptionAllows(state, index)) {
      continue;
    }
    seats.push({ row, seat: index + 1 });
  }
  return seats;
}

export function evaluateOrphanRule(rows: readonly OrphanRow[]): OrphanRuleResult {
  const orphanSeats: OrphanSeat[] = [];
  for (const row of rows) {
    if (row.type !== "SINGLE") {
      continue;
    }
    orphanSeats.push(...blockingSeats(row.label, row.state));
  }
  orphanSeats.sort(
    (left, right) => left.row.localeCompare(right.row, "en") || left.seat - right.seat,
  );
  return {
    valid: orphanSeats.length === 0,
    orphanSeats,
  };
}
