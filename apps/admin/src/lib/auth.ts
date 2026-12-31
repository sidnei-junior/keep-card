import "server-only";

import { redirect } from "next/navigation";

import { type Account, fetchAccount } from "./auth-api";
import { loginPath, sessionExpiredPath } from "./routes";
import { readSessionToken } from "./session";

/**
 * Returns the logged-in admin, or redirects to the login page when the cookie is missing, rejected by the API or
 * belongs to a non-admin account. An API that cannot answer says nothing about the session, so it is kept and the
 * admin is `undefined`.
 */
export async function requireAdmin(): Promise<Account | undefined> {
  const token = await readSessionToken();
  if (!token) {
    redirect(loginPath);
  }
  const account = await fetchAccount(token);
  if (account === "unavailable") {
    return undefined;
  }
  if (account?.role !== "ADMIN") {
    redirect(sessionExpiredPath);
  }
  return account;
}
