import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { adminGetJson, ApiUnavailableError } from "./admin-api";
import { issueCard, listCards, searchCustomers } from "./cards-api";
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

describe("adminGetJson", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("reads JSON with the session token", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json({ ok: 1 })));
    vi.stubGlobal("fetch", fetchMock);

    await expect(adminGetJson("/api/admin/x")).resolves.toEqual({ ok: 1 });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/x",
      expect.objectContaining({ headers: { Authorization: "Bearer token-1" } }),
    );
  });

  it("throws ApiUnavailableError on server errors", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({}, 500))),
    );

    await expect(adminGetJson("/api/admin/x")).rejects.toBeInstanceOf(ApiUnavailableError);
  });
});

describe("listCards", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("reads the admin cards endpoint", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json([])));
    vi.stubGlobal("fetch", fetchMock);

    await expect(listCards()).resolves.toEqual([]);
    expect(fetchMock).toHaveBeenCalledWith("http://localhost:8080/api/admin/cards", expect.anything());
  });
});

describe("issueCard", () => {
  const ana = { id: "c-1", name: "Ana", accountId: null, email: null, phone: null, anonymous: true };
  const card = { id: "k-1", number: 1, issuedAt: "2026-11-30T15:00:00Z", stamps: 0, stampCapacity: 10, customer: ana };

  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it.each([{ customerName: "Ana" }, { customerId: "c-1" }])("posts %j", async (target) => {
    const fetchMock = vi.fn(() => Promise.resolve(json(card, 201)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(issueCard(target)).resolves.toEqual({ ok: true, card });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/cards",
      expect.objectContaining({ method: "POST", body: JSON.stringify(target) }),
    );
  });

  it.each([
    { status: 400, error: "invalid" },
    { status: 404, error: "customer-not-found" },
    { status: 500, error: "unavailable" },
  ])("maps $status to $error", async ({ status, error }) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({}, status))),
    );

    await expect(issueCard({ customerName: "Ana" })).resolves.toEqual({ ok: false, error });
  });

  it("reports network failures as unavailable", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.reject(new TypeError("fetch failed"))),
    );

    await expect(issueCard({ customerName: "Ana" })).resolves.toEqual({ ok: false, error: "unavailable" });
  });

  it("still sends expired sessions to login", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({}, 401))),
    );

    await expect(issueCard({ customerName: "Ana" })).rejects.toThrow("redirect:/login");
  });
});

describe("searchCustomers", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("encodes the query", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json([])));
    vi.stubGlobal("fetch", fetchMock);

    await expect(searchCustomers("Ana & Bia")).resolves.toEqual([]);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/customers?query=Ana+%26+Bia",
      expect.anything(),
    );
  });
});
