import "server-only";

import { redirect } from "next/navigation";

import { type Account, fetchAccount } from "./auth-api";
import { readSessionToken } from "./session";

export const loginPath = "/login";

/**
 * Returns the logged-in admin, or redirects to the login page when the cookie is missing, rejected by the API or
 * belongs to a non-admin account.
 */
export async function requireAdmin(): Promise<Account> {
  const token = await readSessionToken();
  const account = token ? await fetchAccount(token) : undefined;
  if (account?.role !== "ADMIN") {
    redirect(loginPath);
  }
  return account;
}
