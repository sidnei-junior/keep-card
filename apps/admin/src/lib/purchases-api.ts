import "server-only";

import { adminFetch, adminGetJson, ApiUnavailableError } from "./admin-api";
import type { CardOwner } from "./cards-api";

export type PurchaseItem = {
  productId: string;
  productName: string;
  unitPrice: number;
  stampValue: number;
  quantity: number;
};

export type Purchase = {
  id: string;
  customer: CardOwner;
  purchasedOn: string;
  status: "ACTIVE" | "CANCELLED";
  items: PurchaseItem[];
  total: number;
  stamps: number;
  createdAt: string;
  updatedAt: string;
};

export type CardState = { id: string; number: number; stamps: number; stampCapacity: number };

export const purchasesPath = "/api/admin/purchases";

export function listPurchases(customerId?: string): Promise<Purchase[]> {
  const query = customerId ? `?${new URLSearchParams({ customerId })}` : "";
  return adminGetJson(`${purchasesPath}${query}`);
}

export async function getPurchase(id: string): Promise<Purchase | undefined> {
  const response = await adminFetch(`${purchasesPath}/${encodeURIComponent(id)}`);
  if (response.status === 404) {
    return undefined;
  }
  if (!response.ok) {
    throw new ApiUnavailableError(response.status);
  }
  return response.json();
}

export type PurchaseOutcome = { purchase: Purchase; cards: CardState[] };

export type PurchaseError =
  | "customer-not-found"
  | "product-unavailable"
  | "date-in-future"
  | "cancelled"
  | "negative-balance"
  | "not-found"
  | "invalid"
  | "unavailable";

export type PurchaseResult = { ok: true; outcome: PurchaseOutcome } | { ok: false; error: PurchaseError };

const errorsByCode: Record<string, PurchaseError> = {
  "customer-not-found": "customer-not-found",
  "product-unavailable": "product-unavailable",
  "purchase-date-in-future": "date-in-future",
  "purchase-cancelled": "cancelled",
  "negative-balance": "negative-balance",
  "purchase-not-found": "not-found",
};

async function errorOf(response: Response): Promise<PurchaseError> {
  const problem: { code?: string } = await response.json().catch(() => ({}));
  const known = problem.code ? errorsByCode[problem.code] : undefined;
  if (known) {
    return known;
  }
  return response.status === 400 ? "invalid" : "unavailable";
}

async function send(path: string, init: RequestInit): Promise<PurchaseResult> {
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
    return { ok: false, error: await errorOf(response) };
  }
  return { ok: true, outcome: await response.json() };
}

export function registerPurchase(input: {
  customerId: string;
  purchasedOn: string;
  items: { productId: string; quantity: number }[];
}): Promise<PurchaseResult> {
  return send(purchasesPath, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(input),
  });
}

export function editPurchase(
  id: string,
  input: { purchasedOn: string; items: { productId: string; quantity: number }[] },
): Promise<PurchaseResult> {
  return send(`${purchasesPath}/${encodeURIComponent(id)}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(input),
  });
}

export function cancelPurchase(id: string): Promise<PurchaseResult> {
  return send(`${purchasesPath}/${encodeURIComponent(id)}/cancel`, { method: "POST" });
}
