import { NextRequest } from "next/server";
import { describe, expect, it } from "vitest";

import { sessionCookieName } from "@/lib/session-cookie";

import { proxy } from "./proxy";

function request(path: string, withSession: boolean): NextRequest {
  const headers = withSession ? { cookie: `${sessionCookieName}=token-1` } : undefined;
  return new NextRequest(new URL(path, "http://admin.test"), { headers });
}

describe("proxy", () => {
  it.each([
    {
      name: "sends visitors without a session to login",
      path: "/",
      session: false,
      location: "http://admin.test/login",
    },
    {
      name: "sends logged-in admins away from login",
      path: "/login",
      session: true,
      location: "http://admin.test/purchases",
    },
    { name: "lets visitors open login", path: "/login", session: false, location: null },
    { name: "lets sessions through", path: "/", session: true, location: null },
  ])("$name", ({ path, session, location }) => {
    const response = proxy(request(path, session));

    expect(response.headers.get("location")).toBe(location);
    expect(response.cookies.get(sessionCookieName)).toBeUndefined();
  });

  it.each([true, false])("clears a rejected session and opens login (cookie: %s)", (session) => {
    const response = proxy(request("/login?session=expired", session));

    expect(response.headers.get("location")).toBe("http://admin.test/login");
    expect(response.cookies.get(sessionCookieName)).toMatchObject({ value: "", path: "/" });
  });
});
