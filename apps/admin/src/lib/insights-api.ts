import "server-only";

import { adminGetJson } from "./admin-api";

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

export function getSalesSummary(month: string): Promise<SalesSummary> {
  return adminGetJson(`/api/admin/insights/sales?${new URLSearchParams({ month })}`);
}
