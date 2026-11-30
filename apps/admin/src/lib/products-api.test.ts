import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { ApiUnavailableError, getProduct, listProducts } from "./products-api";
import { readSessionToken } from "./session";

vi.mock("server-only", () => ({}));
vi.mock("./session", () => ({ readSessionToken: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

const uva = { id: "p-1", name: "Dindin Uva", price: 300, stampValue: 70, rewardCost: null, active: true };

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("products API", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("lists products with the session token", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json([uva])));
    vi.stubGlobal("fetch", fetchMock);

    await expect(listProducts()).resolves.toEqual([uva]);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/products",
      expect.objectContaining({ headers: { Authorization: "Bearer token-1" } }),
    );
  });

  it("reads one product", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json(uva)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(getProduct("p-1")).resolves.toEqual(uva);
    expect(fetchMock).toHaveBeenCalledWith("http://localhost:8080/api/admin/products/p-1", expect.anything());
  });

  it("returns undefined for an unknown product", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({ code: "product-not-found" }, 404))),
    );

    await expect(getProduct("missing")).resolves.toBeUndefined();
  });

  it.each([401, 403])("sends the admin back to login on %i", async (status) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({}, status))),
    );

    await expect(listProducts()).rejects.toThrow("redirect:/login");
  });

  it("sends visitors without a session to login", async () => {
    vi.mocked(readSessionToken).mockResolvedValue(undefined);

    await expect(listProducts()).rejects.toThrow("redirect:/login");
  });

  it.each([
    { name: "server errors on list", call: listProducts, fetch: () => Promise.resolve(json({}, 500)) },
    { name: "server errors on read", call: () => getProduct("p-1"), fetch: () => Promise.resolve(json({}, 500)) },
    { name: "network failures", call: listProducts, fetch: () => Promise.reject(new TypeError("fetch failed")) },
  ])("throws ApiUnavailableError for $name", async ({ call, fetch }) => {
    vi.stubGlobal("fetch", vi.fn(fetch));

    await expect(call()).rejects.toBeInstanceOf(ApiUnavailableError);
  });
});
