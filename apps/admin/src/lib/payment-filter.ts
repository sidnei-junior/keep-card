import type { PaymentStatus } from "./purchases-api";

export type PaymentFilter = "all" | "paid" | "unchecked";

export const paymentFilters: { filter: PaymentFilter; label: string }[] = [
  { filter: "all", label: "Todas" },
  { filter: "paid", label: "Pagas" },
  { filter: "unchecked", label: "Não pagas" },
];

/** Reads `payment=` from the URL; anything unknown shows every purchase, so a stale link never breaks the list. */
export function choosePaymentFilter(requested: string | string[] | undefined): PaymentFilter {
  return requested === "paid" || requested === "unchecked" ? requested : "all";
}

export function paymentStatusOf(filter: PaymentFilter): PaymentStatus | undefined {
  if (filter === "all") {
    return undefined;
  }
  return filter === "paid" ? "PAID" : "UNCHECKED";
}

export function paymentFilterHref(filter: PaymentFilter): string {
  return filter === "all" ? "/purchases" : `/purchases?payment=${filter}`;
}
