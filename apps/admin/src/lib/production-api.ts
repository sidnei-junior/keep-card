import "server-only";

import { adminFetch, adminGetJson, ApiUnavailableError } from "./admin-api";
import { queryOf } from "./query";

export type ProductionEntry = { productId: string; name: string; quantity: number; unitCost: number; cost: number };

export type ProductionDay = { day: string; quantity: number; cost: number; entries: ProductionEntry[] };

export type ProductionMonth = { month: string; quantity: number; cost: number; days: ProductionDay[] };

export type Stock = { quantity: number; value: number };

/** Units handed out as rewards and what they cost to make, at the cost copied on each redemption. */
export type Rewards = { quantity: number; cost: number };

export type ProductionInsightsDay = {
  day: string;
  made: { productId: string; quantity: number; cost: number }[];
  rewards: Rewards;
  stock: Stock;
};

export type ProductionInsights = {
  month: string;
  quantity: number;
  cost: number;
  batches: number;
  stock: Stock;
  soldCost: number;
  rewards: Rewards;
  days: ProductionInsightsDay[];
};

export type SaveProductionError = "invalid" | "product-not-found" | "future" | "unavailable";

export type SaveProductionResult = { ok: true; day: ProductionDay } | { ok: false; error: SaveProductionError };

const productionPath = "/api/admin/production";

export function getProduction(month: string): Promise<ProductionMonth> {
  return adminGetJson(`${productionPath}?${new URLSearchParams({ month })}`);
}

export function getProductionInsights(month: string, products: string[] = []): Promise<ProductionInsights> {
  return adminGetJson(`${productionPath}/insights?${queryOf({ month, products })}`);
}

const problemErrors: Record<string, SaveProductionError> = {
  "product-not-found": "product-not-found",
  "production-date-in-future": "future",
};

export async function saveProductionDay(
  day: string,
  entries: { productId: string; quantity: number }[],
): Promise<SaveProductionResult> {
  let response: Response;
  try {
    response = await adminFetch(`${productionPath}/${encodeURIComponent(day)}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ entries }),
    });
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return { ok: false, error: "unavailable" };
    }
    throw error;
  }
  if (response.status === 400) {
    const problem: { code?: string } = await response.json().catch(() => ({}));
    return { ok: false, error: problemErrors[problem.code ?? ""] ?? "invalid" };
  }
  if (!response.ok) {
    return { ok: false, error: "unavailable" };
  }
  return { ok: true, day: await response.json() };
}
