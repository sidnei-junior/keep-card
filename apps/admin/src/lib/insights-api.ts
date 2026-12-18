import "server-only";

import { adminGetJson } from "./admin-api";
import { queryOf } from "./query";

export type Sale = { productId: string; quantity: number; revenue: number };

export type SalesDay = { day: string; sales: Sale[] };

export type ProductSales = Sale & { name: string };

export type SalesSummary = {
  month: string;
  quantity: number;
  revenue: number;
  products: ProductSales[];
  days: SalesDay[];
  previous: { from: string; to: string; quantity: number; revenue: number };
};

/** Only the chosen products count in the totals, the days and the previous period; the ranking keeps every one. */
export function getSalesSummary(month: string, products: string[] = []): Promise<SalesSummary> {
  return adminGetJson(`/api/admin/insights/sales?${queryOf({ month, products })}`);
}
