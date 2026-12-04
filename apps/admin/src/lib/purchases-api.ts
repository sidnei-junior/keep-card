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
