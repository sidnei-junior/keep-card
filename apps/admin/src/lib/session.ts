import "server-only";

import { cookies } from "next/headers";

import { sessionCookieName } from "./session-cookie";

export async function readSessionToken(): Promise<string | undefined> {
  return (await cookies()).get(sessionCookieName)?.value;
}

export async function saveSession(token: string, expiresAt: Date): Promise<void> {
  (await cookies()).set(sessionCookieName, token, {
    httpOnly: true,
    secure: process.env.NODE_ENV === "production",
    sameSite: "lax",
    path: "/",
    expires: expiresAt,
  });
}

export async function clearSession(): Promise<void> {
  (await cookies()).delete(sessionCookieName);
}
