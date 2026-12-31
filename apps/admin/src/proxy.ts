import { type NextRequest, NextResponse } from "next/server";

import { homePath, loginPath } from "@/lib/routes";
import { sessionCookieName } from "@/lib/session-cookie";

/**
 * Optimistic check only: sends visitors without a session cookie to the login page, and logged-in admins away from
 * it. The real check (token valid and role ADMIN) happens on the server in `requireAdmin`, which sends a rejected session
 * to `sessionExpiredPath` so its cookie is cleared here.
 */
export function proxy(request: NextRequest) {
  const hasSession = request.cookies.has(sessionCookieName);
  const onLogin = request.nextUrl.pathname === loginPath;

  if (onLogin && request.nextUrl.searchParams.get("session") === "expired") {
    const response = NextResponse.redirect(new URL(loginPath, request.url));
    response.cookies.delete(sessionCookieName);
    return response;
  }
  if (!hasSession && !onLogin) {
    return NextResponse.redirect(new URL(loginPath, request.url));
  }
  if (hasSession && onLogin) {
    return NextResponse.redirect(new URL(homePath, request.url));
  }
  return NextResponse.next();
}

export const config = {
  matcher: ["/((?!_next/static|_next/image|favicon.ico).*)"],
};
