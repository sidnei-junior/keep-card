const isoMonth = /^\d{4}-(?:0[1-9]|1[0-2])$/u;
const storeDay = new Intl.DateTimeFormat("en-CA", { dateStyle: "short", timeZone: "America/Sao_Paulo" });
const monthName = new Intl.DateTimeFormat("pt-BR", { month: "long", timeZone: "UTC" });

function firstDay(month: string): Date {
  return new Date(`${month}-01T00:00:00Z`);
}

/** The store's month at an instant, as `2026-12`. */
export function monthOf(instant: Date): string {
  return storeDay.format(instant).slice(0, 7);
}

/** The month asked for in the URL; anything invalid or in the future falls back to the current one. */
export function chooseMonth(requested: string | string[] | undefined, current: string): string {
  return typeof requested === "string" && isoMonth.test(requested) && requested <= current ? requested : current;
}

export function shiftMonth(month: string, by: number): string {
  const date = firstDay(month);
  date.setUTCMonth(date.getUTCMonth() + by);
  return date.toISOString().slice(0, 7);
}

export function daysIn(month: string): number {
  const date = firstDay(shiftMonth(month, 1));
  date.setUTCDate(0);
  return date.getUTCDate();
}

/** `2026-12` reads as `dezembro`. */
export function formatMonthName(month: string): string {
  return monthName.format(firstDay(month));
}

/** `2026-12` reads as `Dezembro 2026`. */
export function formatMonth(month: string): string {
  const name = formatMonthName(month);
  return `${name.charAt(0).toUpperCase()}${name.slice(1)} ${month.slice(0, 4)}`;
}
