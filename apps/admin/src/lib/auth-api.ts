import { apiBaseUrl } from "./config";

export type Account = {
  id: string;
  name: string;
  email: string;
  role: "CUSTOMER" | "ADMIN";
};

export type LoginError = "invalid-credentials" | "not-admin" | "unavailable";

export type LoginResult =
  { ok: true; accessToken: string; expiresAt: Date; account: Account } | { ok: false; error: LoginError };

const requestTimeoutMs = 10_000;
const rejectedStatuses = new Set([401, 403, 404]);

/**
 * Logs in against the API and accepts only admin accounts, so a customer token never becomes an admin session.
 */
export async function logInAdmin(email: string, password: string): Promise<LoginResult> {
  let response: Response;
  try {
    response = await fetch(`${apiBaseUrl()}/api/auth/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password }),
      signal: AbortSignal.timeout(requestTimeoutMs),
    });
  } catch {
    return { ok: false, error: "unavailable" };
  }
  if (response.status === 401) {
    return { ok: false, error: "invalid-credentials" };
  }
  if (!response.ok) {
    return { ok: false, error: "unavailable" };
  }
  const body: { accessToken: string; expiresAt: string; account: Account } = await response.json();
  if (body.account.role !== "ADMIN") {
    return { ok: false, error: "not-admin" };
  }
  return { ok: true, accessToken: body.accessToken, expiresAt: new Date(body.expiresAt), account: body.account };
}

/** Reads who owns a token: `undefined` when the API rejects it, `"unavailable"` when the API cannot tell. */
export async function fetchAccount(token: string): Promise<Account | "unavailable" | undefined> {
  try {
    const response = await fetch(`${apiBaseUrl()}/api/auth/me`, {
      headers: { Authorization: `Bearer ${token}` },
      signal: AbortSignal.timeout(requestTimeoutMs),
    });
    if (rejectedStatuses.has(response.status)) {
      return undefined;
    }
    return response.ok ? await response.json() : "unavailable";
  } catch {
    return "unavailable";
  }
}
