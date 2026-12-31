import type { PaymentFilter } from "./payment-filter";
import { queryOf } from "./query";

/** What the purchases list shows, as kept in its URL. */
export type PurchaseListView = { payment: PaymentFilter; page: number };

export const purchasesPerPage = 50;

const pageNumber = /^[1-9]\d{0,5}$/u;

/** Reads `page=` from the URL; anything that is not a page number opens the first page. */
export function choosePage(requested: string | string[] | undefined): number {
  return typeof requested === "string" && pageNumber.test(requested) ? Number(requested) : 1;
}

export function pageCount(total: number): number {
  return Math.max(1, Math.ceil(total / purchasesPerPage));
}

/** Links to a view of the list; what is left out goes back to its default, so a new filter opens on page 1. */
export function purchasesHref({ payment = "all", page = 1 }: Partial<PurchaseListView>): string {
  const query = queryOf({ payment: payment === "all" ? "" : payment, page: page === 1 ? "" : String(page) });
  return query === "" ? "/purchases" : `/purchases?${query}`;
}
