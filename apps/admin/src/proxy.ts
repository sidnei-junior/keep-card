import { type NextRequest, NextResponse } from "next/server";

import { homePath } from "@/lib/routes";
import { sessionCookieName } from "@/lib/session-cookie";

const loginPath = "/login";

/**
 * Optimistic check only: sends visitors without a session cookie to the login page, and logged-in admins away from
 * it. The real check (token valid and role ADMIN) happens on the server in `requireAdmin`.
 */
export function proxy(request: NextRequest) {
  const hasSession = request.cookies.has(sessionCookieName);
  const onLogin = request.nextUrl.pathname === loginPath;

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
