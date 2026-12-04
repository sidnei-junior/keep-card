import "server-only";

import { adminFetch, adminGetJson, ApiUnavailableError } from "./admin-api";
import type { CardOwner } from "./cards-api";
import type { CardState } from "./purchases-api";

export type Redemption = {
  id: string;
  customer: CardOwner;
  productId: string;
  productName: string;
  cost: number;
  status: "ACTIVE" | "CANCELLED";
  createdAt: string;
  updatedAt: string;
};

export type Reward = { productId: string; name: string; cost: number; missing: number };

export type Rewards = { available: number; rewards: Reward[] };

export const redemptionsPath = "/api/admin/redemptions";

export function listRedemptions(): Promise<Redemption[]> {
  return adminGetJson(redemptionsPath);
}

export type RedemptionError =
  | "customer-not-found"
  | "customer-not-linked"
  | "reward-unavailable"
  | "insufficient-stamps"
  | "not-found"
  | "cancelled"
  | "unavailable";

export type RedemptionOutcome = { redemption: Redemption; cards: CardState[] };

export type Result<T> = { ok: true; value: T } | { ok: false; error: RedemptionError };

const errorsByCode: Record<string, RedemptionError> = {
  "customer-not-found": "customer-not-found",
  "customer-not-linked": "customer-not-linked",
  "reward-unavailable": "reward-unavailable",
  "insufficient-stamps": "insufficient-stamps",
  "redemption-not-found": "not-found",
  "redemption-cancelled": "cancelled",
};

async function send<T>(path: string, init?: RequestInit): Promise<Result<T>> {
  let response: Response;
  try {
    response = await adminFetch(path, init);
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return { ok: false, error: "unavailable" };
    }
    throw error;
  }
  if (!response.ok) {
    const problem: { code?: string } = await response.json().catch(() => ({}));
    return { ok: false, error: (problem.code && errorsByCode[problem.code]) || "unavailable" };
  }
  return { ok: true, value: await response.json() };
}

export function getRewards(customerId: string): Promise<Result<Rewards>> {
  return send(`${redemptionsPath}/rewards?${new URLSearchParams({ customerId })}`);
}

export function redeemReward(customerId: string, productId: string): Promise<Result<RedemptionOutcome>> {
  return send(redemptionsPath, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ customerId, productId }),
  });
}

export function cancelRedemption(id: string): Promise<Result<RedemptionOutcome>> {
  return send(`${redemptionsPath}/${encodeURIComponent(id)}/cancel`, { method: "POST" });
}
