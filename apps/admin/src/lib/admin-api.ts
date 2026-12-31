import "server-only";

import { redirect } from "next/navigation";

import { apiBaseUrl } from "./config";
import { loginPath, sessionExpiredPath } from "./routes";
import { readSessionToken } from "./session";

const requestTimeoutMs = 10_000;
const unauthorized = new Set([401, 403]);

export class ApiUnavailableError extends Error {
  constructor(cause?: unknown) {
    super("The API is unavailable", { cause });
  }
}

/** Calls an admin endpoint with the session token; an expired or non-admin session goes back to the login page. */
export async function adminFetch(path: string, init: RequestInit = {}): Promise<Response> {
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
    redirect(sessionExpiredPath);
  }
  return response;
}

export async function adminGetJson<T>(path: string): Promise<T> {
  const response = await adminFetch(path);
  if (!response.ok) {
    throw new ApiUnavailableError(response.status);
  }
  return response.json();
}
