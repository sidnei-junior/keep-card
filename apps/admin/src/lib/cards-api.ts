import "server-only";

import { adminFetch, adminGetJson, ApiUnavailableError } from "./admin-api";

export type CardOwner = {
  id: string;
  name: string;
  accountId: string | null;
  email: string | null;
  phone: string | null;
  anonymous: boolean;
};

export type Card = {
  id: string;
  number: number;
  issuedAt: string;
  stamps: number;
  redeemed: number;
  stampCapacity: number;
  customer: CardOwner;
};

const cardsPath = "/api/admin/cards";

export function listCards(): Promise<Card[]> {
  return adminGetJson(cardsPath);
}

export type IssueTarget = { customerId: string } | { customerName: string; customerPhone?: string };

export type IssueError = "customer-not-found" | "invalid" | "unavailable";

export type IssueResult = { ok: true; card: Card } | { ok: false; error: IssueError };

const issueErrors: Record<number, IssueError> = { 400: "invalid", 404: "customer-not-found" };

export async function issueCard(target: IssueTarget): Promise<IssueResult> {
  let response: Response;
  try {
    response = await adminFetch(cardsPath, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(target),
    });
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return { ok: false, error: "unavailable" };
    }
    throw error;
  }
  if (!response.ok) {
    return { ok: false, error: issueErrors[response.status] ?? "unavailable" };
  }
  return { ok: true, card: await response.json() };
}

export function searchCustomers(query: string): Promise<CardOwner[]> {
  return adminGetJson(`/api/admin/customers?${new URLSearchParams({ query })}`);
}

export type LinkError = "already-linked" | "not-found" | "unavailable";

export type LinkResult = { ok: true; customer: CardOwner } | { ok: false; error: LinkError };

const linkErrors: Record<number, LinkError> = { 404: "not-found", 409: "already-linked" };

export async function linkCustomer(customerId: string, accountId: string): Promise<LinkResult> {
  let response: Response;
  try {
    response = await adminFetch(`/api/admin/customers/${encodeURIComponent(customerId)}/link`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ accountId }),
    });
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return { ok: false, error: "unavailable" };
    }
    throw error;
  }
  if (!response.ok) {
    return { ok: false, error: linkErrors[response.status] ?? "unavailable" };
  }
  return { ok: true, customer: await response.json() };
}
