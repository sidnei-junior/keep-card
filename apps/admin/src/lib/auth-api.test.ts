import { afterEach, describe, expect, it, vi } from "vitest";

import { fetchAccount, logInAdmin } from "./auth-api";

const admin = { id: "a-1", name: "Admin", email: "admin@store.test", role: "ADMIN" };
const customer = { ...admin, role: "CUSTOMER" };

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("logInAdmin", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("returns the session for an admin", async () => {
    const fetchMock = vi.fn(() =>
      Promise.resolve(json({ accessToken: "t", expiresAt: "2026-12-01T00:00:00Z", account: admin })),
    );
    vi.stubGlobal("fetch", fetchMock);

    const result = await logInAdmin("admin@store.test", "secret");

    expect(result).toEqual({
      ok: true,
      accessToken: "t",
      expiresAt: new Date("2026-12-01T00:00:00Z"),
      account: admin,
    });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/auth/login",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ email: "admin@store.test", password: "secret" }),
      }),
    );
  });

  it.each([
    {
      name: "customer accounts",
      fetch: () => Promise.resolve(json({ accessToken: "t", expiresAt: "2026-12-01T00:00:00Z", account: customer })),
      error: "not-admin",
    },
    {
      name: "wrong password",
      fetch: () => Promise.resolve(json({ code: "invalid-credentials" }, 401)),
      error: "invalid-credentials",
    },
    { name: "server errors", fetch: () => Promise.resolve(json({}, 500)), error: "unavailable" },
    { name: "network failures", fetch: () => Promise.reject(new TypeError("fetch failed")), error: "unavailable" },
  ])("rejects $name", async ({ fetch, error }) => {
    vi.stubGlobal("fetch", vi.fn(fetch));

    await expect(logInAdmin("x@store.test", "secret")).resolves.toEqual({ ok: false, error });
  });
});

describe("fetchAccount", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("sends the bearer token and returns the account", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json(admin)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(fetchAccount("token-1")).resolves.toEqual(admin);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/auth/me",
      expect.objectContaining({ headers: { Authorization: "Bearer token-1" } }),
    );
  });

  it.each([
    { name: "rejected tokens", fetch: () => Promise.resolve(json({}, 401)), result: undefined },
    { name: "accounts that are gone", fetch: () => Promise.resolve(json({}, 404)), result: undefined },
    { name: "server errors", fetch: () => Promise.resolve(json({}, 502)), result: "unavailable" },
    { name: "network failures", fetch: () => Promise.reject(new TypeError("fetch failed")), result: "unavailable" },
  ])("returns $result for $name", async ({ fetch, result }) => {
    vi.stubGlobal("fetch", vi.fn(fetch));

    await expect(fetchAccount("token-1")).resolves.toBe(result);
  });
});
