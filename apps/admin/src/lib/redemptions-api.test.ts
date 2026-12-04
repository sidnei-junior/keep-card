import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { ApiUnavailableError } from "./admin-api";
import { cancelRedemption, getRewards, listRedemptions, redeemReward } from "./redemptions-api";
import { readSessionToken } from "./session";

vi.mock("server-only", () => ({}));
vi.mock("./session", () => ({ readSessionToken: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("redemptions API", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("lists redemptions and reads a customer's rewards", async () => {
    const fetchMock = vi.fn((url: string) =>
      Promise.resolve(json(url.includes("rewards") ? { available: 50, rewards: [] } : [])),
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(listRedemptions()).resolves.toEqual([]);
    await expect(getRewards("c-1")).resolves.toEqual({ ok: true, value: { available: 50, rewards: [] } });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/redemptions/rewards?customerId=c-1",
      expect.anything(),
    );
  });

  it("redeems and cancels", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json({ redemption: { id: "r-1" }, cards: [] })));
    vi.stubGlobal("fetch", fetchMock);

    await expect(redeemReward("c-1", "p-2")).resolves.toMatchObject({ ok: true });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/redemptions",
      expect.objectContaining({ method: "POST", body: JSON.stringify({ customerId: "c-1", productId: "p-2" }) }),
    );
    await expect(cancelRedemption("r-1")).resolves.toMatchObject({ ok: true });
    expect(fetchMock).toHaveBeenLastCalledWith(
      "http://localhost:8080/api/admin/redemptions/r-1/cancel",
      expect.objectContaining({ method: "POST" }),
    );
  });

  it.each([
    { status: 409, code: "insufficient-stamps", error: "insufficient-stamps" },
    { status: 409, code: "customer-not-linked", error: "customer-not-linked" },
    { status: 400, code: "reward-unavailable", error: "reward-unavailable" },
    { status: 404, code: "redemption-not-found", error: "not-found" },
    { status: 409, code: "redemption-cancelled", error: "cancelled" },
    { status: 500, code: undefined, error: "unavailable" },
  ])("maps $status $code to $error", async ({ status, code, error }) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({ code }, status))),
    );

    await expect(redeemReward("c-1", "p-2")).resolves.toEqual({ ok: false, error });
  });

  it("reports an unreachable API", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.reject(new TypeError("fetch failed"))),
    );

    await expect(cancelRedemption("r-1")).resolves.toEqual({ ok: false, error: "unavailable" });
    await expect(listRedemptions()).rejects.toBeInstanceOf(ApiUnavailableError);
  });
});
