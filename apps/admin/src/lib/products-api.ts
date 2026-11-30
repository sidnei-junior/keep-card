import "server-only";

import { redirect } from "next/navigation";

import { loginPath } from "./auth";
import { apiBaseUrl } from "./config";
import { readSessionToken } from "./session";

export type Product = {
  id: string;
  name: string;
  price: number;
  stampValue: number;
  rewardCost: number | null;
  active: boolean;
};

export type ProductInput = Omit<Product, "id">;

export type SaveError = "name-taken" | "not-found" | "invalid" | "unavailable";

export type SaveResult = { ok: true; product: Product } | { ok: false; error: SaveError };

const productsPath = "/api/admin/products";
const requestTimeoutMs = 10_000;
const unauthorized = new Set([401, 403]);

export class ApiUnavailableError extends Error {
  constructor(cause?: unknown) {
    super("The API is unavailable", { cause });
  }
}

/** Calls an admin endpoint with the session token; an expired or non-admin session goes back to the login page. */
async function adminFetch(path: string, init: RequestInit = {}): Promise<Response> {
  const token = await readSessionToken();
  if (!token) {
    redirect(loginPath);
  }
  let response: Response;
  try {
    response = await fetch(`${apiBaseUrl()}${path}`, {
      ...init,
      headers: { ...init.headers, Authorization: `Bearer ${token}` },
      signal: AbortSignal.timeout(requestTimeoutMs),
    });
  } catch (error) {
    throw new ApiUnavailableError(error);
  }
  if (unauthorized.has(response.status)) {
    redirect(loginPath);
  }
  return response;
}

export async function listProducts(): Promise<Product[]> {
  const response = await adminFetch(productsPath);
  if (!response.ok) {
    throw new ApiUnavailableError(response.status);
  }
  return response.json();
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
