import { isCalendarDay } from "./calendar-day";
import type { PaymentFilter } from "./payment-filter";
import { queryOf } from "./query";

/** What the purchases list shows, as kept in its URL; an empty day means any day. */
export type PurchaseListView = { payment: PaymentFilter; day: string; page: number };

export const purchasesPerPage = 50;

/** Older than any purchase; keeps a year still being typed, like `0202`, from being searched. */
export const firstPurchaseDay = "2000-01-01";

const pageNumber = /^[1-9]\d{0,5}$/u;

/** Reads `page=` from the URL; anything that is not a page number opens the first page. */
export function choosePage(requested: string | string[] | undefined): number {
  return typeof requested === "string" && pageNumber.test(requested) ? Number(requested) : 1;
}

/** Reads `day=` from the URL; anything invalid or after today shows every day. */
export function choosePurchaseDay(requested: string | string[] | undefined, today: string): string {
  return typeof requested === "string" &&
    isCalendarDay(requested) &&
    requested >= firstPurchaseDay &&
    requested <= today
    ? requested
    : "";
}

export function pageCount(total: number): number {
  return Math.max(1, Math.ceil(total / purchasesPerPage));
}

/** Links to a view of the list; what is left out goes back to its default, so a new filter opens on page 1. */
export function purchasesHref({ payment = "all", day = "", page = 1 }: Partial<PurchaseListView>): string {
  const query = queryOf({ payment: payment === "all" ? "" : payment, day, page: page === 1 ? "" : String(page) });
  return query === "" ? "/purchases" : `/purchases?${query}`;
}
