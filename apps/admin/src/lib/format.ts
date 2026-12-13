const centsPerReal = 100;
const hundredthsPerStamp = 100;
const wholeInput = /^\d{1,5}$/u;
const decimalInput = /^\d{1,7}(?:[.,]\d{1,2})?$/u;

const currency = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const stamps = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 });
const money = new Intl.NumberFormat("pt-BR", { minimumFractionDigits: 2, useGrouping: false });

export function formatPrice(cents: number): string {
  return currency.format(cents / centsPerReal).replace(/\s/u, " ");
}

/** Stamps are whole but the API sends them in hundredths, so `700` reads as `7`. */
export function formatStamps(hundredths: number): string {
  return stamps.format(hundredths / hundredthsPerStamp);
}

/** Stamps with their unit: `1 carimbo`, `7 carimbos`. */
export function formatStampCount(hundredths: number): string {
  return `${formatStamps(hundredths)} ${hundredths === hundredthsPerStamp ? "carimbo" : "carimbos"}`;
}

/** Price as typed in a form field: `350` becomes `3,50`. */
export function formatPriceInput(cents: number): string {
  return money.format(cents / centsPerReal);
}

/**
 * Reads a non-negative number with up to two decimals typed with a comma or a dot (`3,5`, `3.50`, `10`) as
 * hundredths, the unit the API uses for cents. Returns `undefined` for anything else.
 */
export function parseHundredths(text: string): number | undefined {
  const trimmed = text.trim();
  if (!decimalInput.test(trimmed)) {
    return undefined;
  }
  const [whole, fraction = ""] = trimmed.split(/[.,]/u);
  return Number(whole) * 100 + Number(fraction.padEnd(2, "0"));
}

/** Reads a whole number of stamps as the hundredths the API uses. Returns `undefined` for fractions and anything else. */
export function parseStamps(text: string): number | undefined {
  const trimmed = text.trim();
  return wholeInput.test(trimmed) ? Number(trimmed) * hundredthsPerStamp : undefined;
}

const cardNumberDigits = 5;
const date = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeZone: "America/Sao_Paulo" });

/** Card numbers are sequential; `42` reads as `#00042`, longer numbers keep all their digits. */
export function formatCardNumber(cardNumber: number): string {
  return `#${String(cardNumber).padStart(cardNumberDigits, "0")}`;
}

export function formatDate(isoInstant: string): string {
  return date.format(new Date(isoInstant));
}

const brazilCountryCode = "55";
const localPhoneDigits = /^(\d{2})(\d{4,5})(\d{4})$/u;

/**
 * Phones are stored as digits: `84998183984` reads as `(84) 99818-3984` and `5584998183984` keeps the country
 * code as `+55 (84) 99818-3984`. Anything else is shown as stored.
 */
export function formatPhone(digits: string): string {
  const hasCountry = digits.length > 11 && digits.startsWith(brazilCountryCode);
  const local = hasCountry ? digits.slice(brazilCountryCode.length) : digits;
  const parts = localPhoneDigits.exec(local);
  if (!parts) {
    return digits;
  }
  const [, area, prefix, line] = parts;
  return `${hasCountry ? `+${brazilCountryCode} ` : ""}(${area}) ${prefix}-${line}`;
}

const isoDay = /^(\d{4})-(\d{2})-(\d{2})$/u;

/** Purchase days come as `2026-11-20` with no time, so they are shown as written instead of shifted by a time zone. */
export function formatDay(day: string): string {
  const parts = isoDay.exec(day);
  if (!parts) {
    return day;
  }
  const [, year, month, date] = parts;
  return `${date}/${month}/${year}`;
}

/** A card's stamps out of its capacity, e.g. `7 de 10`. */
export function formatCardStamps(hundredths: number, capacity: number): string {
  return `${formatStamps(hundredths)} de ${capacity}`;
}
