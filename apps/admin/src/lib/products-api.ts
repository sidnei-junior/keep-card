import "server-only";

import { adminFetch, adminGetJson, ApiUnavailableError } from "./admin-api";
import type { ProductColor } from "./product-colors";

export type Product = {
  id: string;
  name: string;
  price: number;
  stampValue: number;
  rewardCost: number | null;
  active: boolean;
  color: ProductColor;
  productionCost: number;
};

export type CatalogProduct = Product & { createdAt: string };

export type ProductInput = Omit<Product, "id">;

export type SaveError = "name-taken" | "not-found" | "invalid" | "unavailable";

export type SaveResult = { ok: true; product: Product } | { ok: false; error: SaveError };

const productsPath = "/api/admin/products";

export function listProducts(): Promise<CatalogProduct[]> {
  return adminGetJson(productsPath);
}

export async function getProduct(id: string): Promise<Product | undefined> {
  const response = await adminFetch(`${productsPath}/${encodeURIComponent(id)}`);
  if (response.status === 404) {
    return undefined;
  }
  if (!response.ok) {
    throw new ApiUnavailableError(response.status);
  }
  return response.json();
}

const saveErrors: Record<number, SaveError> = { 400: "invalid", 404: "not-found", 409: "name-taken" };

export async function saveProduct(input: ProductInput, id?: string): Promise<SaveResult> {
  let response: Response;
  try {
    response = await adminFetch(id ? `${productsPath}/${encodeURIComponent(id)}` : productsPath, {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
    });
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return { ok: false, error: "unavailable" };
    }
    throw error;
  }
  if (!response.ok) {
    return { ok: false, error: saveErrors[response.status] ?? "unavailable" };
  }
  return { ok: true, product: await response.json() };
}
