import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { ApiUnavailableError } from "./admin-api";
import {
  cancelPurchase,
  checkPayment,
  editPurchase,
  getPurchase,
  listPurchases,
  registerPurchase,
} from "./purchases-api";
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
    { payment: "UNCHECKED" as const, url: "http://localhost:8080/api/admin/purchases?payment=UNCHECKED" },
    {
      customerId: "c-9",
      payment: "PAID" as const,
      url: "http://localhost:8080/api/admin/purchases?customerId=c-9&payment=PAID",
    },
  ])("lists purchases from $url", async ({ customerId, payment, url }) => {
    const fetchMock = vi.fn(() => Promise.resolve(json([purchase])));
    vi.stubGlobal("fetch", fetchMock);

    await expect(listPurchases(customerId, payment)).resolves.toEqual([purchase]);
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

describe("registerPurchase", () => {
  const input = { customerId: "c-1", purchasedOn: "2026-12-04", items: [{ productId: "p-1", quantity: 2 }] };

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  it("posts the purchase and returns the outcome", async () => {
    const outcome = { purchase, cards: [{ id: "k-1", number: 1, stamps: 140, stampCapacity: 10 }] };
    const fetchMock = vi.fn(() => Promise.resolve(json(outcome, 201)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(registerPurchase(input)).resolves.toEqual({ ok: true, outcome });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/purchases",
      expect.objectContaining({ method: "POST", body: JSON.stringify(input) }),
    );
  });

  it.each([
    { status: 404, body: { code: "customer-not-found" }, error: "customer-not-found" },
    { status: 400, body: { code: "product-unavailable" }, error: "product-unavailable" },
    { status: 400, body: { code: "purchase-date-in-future" }, error: "date-in-future" },
    { status: 409, body: { code: "negative-balance" }, error: "negative-balance" },
    { status: 400, body: { title: "Bad Request" }, error: "invalid" },
    { status: 500, body: {}, error: "unavailable" },
  ])("maps $status $body.code to $error", async ({ status, body, error }) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json(body, status))),
    );

    await expect(registerPurchase(input)).resolves.toEqual({ ok: false, error });
  });

  it("reports an unreachable API", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.reject(new TypeError("fetch failed"))),
    );

    await expect(registerPurchase(input)).resolves.toEqual({ ok: false, error: "unavailable" });
  });
});

describe("editPurchase and cancelPurchase", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("puts the corrected items and posts cancellations", async () => {
    const outcome = { purchase, cards: [] };
    const fetchMock = vi.fn(() => Promise.resolve(json(outcome)));
    vi.stubGlobal("fetch", fetchMock);
    const input = { purchasedOn: "2026-12-03", items: [{ productId: "p-1", quantity: 1 }] };

    await expect(editPurchase("u-1", input)).resolves.toEqual({ ok: true, outcome });
    await expect(cancelPurchase("u-1")).resolves.toEqual({ ok: true, outcome });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/purchases/u-1",
      expect.objectContaining({ method: "PUT", body: JSON.stringify(input) }),
    );
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/purchases/u-1/cancel",
      expect.objectContaining({ method: "POST" }),
    );
  });

  it.each([
    { code: "purchase-cancelled", error: "cancelled" },
    { code: "purchase-not-found", error: "not-found" },
  ])("maps $code to $error", async ({ code, error }) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({ code }, code === "purchase-cancelled" ? 409 : 404))),
    );

    await expect(cancelPurchase("u-1")).resolves.toEqual({ ok: false, error });
  });
});

describe("checkPayment", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it.each([
    { payment: "PAID" as const, url: "http://localhost:8080/api/admin/purchases/u-1/pay" },
    { payment: "UNCHECKED" as const, url: "http://localhost:8080/api/admin/purchases/u-1/unpay" },
  ])("posts $payment to $url and returns the purchase", async ({ payment, url }) => {
    const fetchMock = vi.fn(() => Promise.resolve(json(purchase)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(checkPayment("u-1", payment)).resolves.toEqual({ ok: true, purchase });
    expect(fetchMock).toHaveBeenCalledWith(url, expect.objectContaining({ method: "POST" }));
  });

  it("explains that a cancelled purchase cannot be checked", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({ code: "purchase-cancelled" }, 409))),
    );

    await expect(checkPayment("u-1", "PAID")).resolves.toEqual({ ok: false, error: "cancelled" });
  });
});
