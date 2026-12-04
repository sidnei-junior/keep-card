import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { ApiUnavailableError } from "./admin-api";
import { getPurchase, listPurchases } from "./purchases-api";
import { readSessionToken } from "./session";

vi.mock("server-only", () => ({}));
vi.mock("./session", () => ({ readSessionToken: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

const purchase = { id: "u-1", purchasedOn: "2026-12-04", status: "ACTIVE", items: [], total: 0, stamps: 0 };

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("purchases API", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it.each([
    { customerId: undefined, url: "http://localhost:8080/api/admin/purchases" },
    { customerId: "c-9", url: "http://localhost:8080/api/admin/purchases?customerId=c-9" },
  ])("lists purchases from $url", async ({ customerId, url }) => {
    const fetchMock = vi.fn(() => Promise.resolve(json([purchase])));
    vi.stubGlobal("fetch", fetchMock);

    await expect(listPurchases(customerId)).resolves.toEqual([purchase]);
    expect(fetchMock).toHaveBeenCalledWith(url, expect.anything());
  });

  it.each([
    { status: 200, result: purchase },
    { status: 404, result: undefined },
  ])("gets one purchase ($status)", async ({ status, result }) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json(purchase, status))),
    );

    await expect(getPurchase("u-1")).resolves.toEqual(result);
  });

  it("reports other failures as an unavailable API", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({}, 500))),
    );

    await expect(getPurchase("u-1")).rejects.toBeInstanceOf(ApiUnavailableError);
  });
});
