const centsPerReal = 100;
const hundredthsPerStamp = 100;
const decimalInput = /^\d{1,7}(?:[.,]\d{1,2})?$/u;

const currency = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const stamps = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 });
const money = new Intl.NumberFormat("pt-BR", { minimumFractionDigits: 2, useGrouping: false });

export function formatPrice(cents: number): string {
  return currency.format(cents / centsPerReal).replace(/\s/u, " ");
}

/** Stamps are stored in hundredths, so `70` reads as `0,7`. */
export function formatStamps(hundredths: number): string {
  return stamps.format(hundredths / hundredthsPerStamp);
}

/** Price as typed in a form field: `350` becomes `3,50`. */
export function formatPriceInput(cents: number): string {
  return money.format(cents / centsPerReal);
}

/**
 * Reads a non-negative number with up to two decimals typed with a comma or a dot (`3,5`, `3.50`, `10`) as
 * hundredths, the unit the API uses for both cents and stamps. Returns `undefined` for anything else.
 */
export function parseHundredths(text: string): number | undefined {
  const trimmed = text.trim();
  if (!decimalInput.test(trimmed)) {
    return undefined;
  }
  const [whole, fraction = ""] = trimmed.split(/[.,]/u);
  return Number(whole) * 100 + Number(fraction.padEnd(2, "0"));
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
