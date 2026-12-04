import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { linkCustomer } from "./cards-api";
import { readSessionToken } from "./session";

vi.mock("server-only", () => ({}));
vi.mock("./session", () => ({ readSessionToken: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

const linked = {
  id: "c-9",
  name: "Bia Balcão",
  accountId: "a-7",
  email: "bia@example.com",
  phone: null,
  anonymous: false,
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("linkCustomer", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("posts the account and returns the linked customer", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(json(linked)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(linkCustomer("c-9", "a-7")).resolves.toEqual({ ok: true, customer: linked });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/customers/c-9/link",
      expect.objectContaining({ method: "POST", body: JSON.stringify({ accountId: "a-7" }) }),
    );
  });

  it.each([
    { status: 404, error: "not-found" },
    { status: 409, error: "already-linked" },
    { status: 500, error: "unavailable" },
  ])("maps $status to $error", async ({ status, error }) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(json({ status }, status))),
    );

    await expect(linkCustomer("c-9", "a-7")).resolves.toEqual({ ok: false, error });
  });

  it("reports an unreachable API", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.reject(new TypeError("fetch failed"))),
    );

    await expect(linkCustomer("c-9", "a-7")).resolves.toEqual({ ok: false, error: "unavailable" });
  });
});
