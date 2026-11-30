const centsPerReal = 100;
const hundredthsPerStamp = 100;

const currency = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const stamps = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 });

export function formatPrice(cents: number): string {
  return currency.format(cents / centsPerReal).replace(/\s/u, " ");
}

/** Stamps are stored in hundredths, so `70` reads as `0,7`. */
export function formatStamps(hundredths: number): string {
  return stamps.format(hundredths / hundredthsPerStamp);
}
