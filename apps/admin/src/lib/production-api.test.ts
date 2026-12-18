import { afterEach, describe, expect, it, vi } from "vitest";

import { ApiUnavailableError } from "./admin-api";
import { getProduction, getProductionInsights, saveProductionDay } from "./production-api";

vi.mock("server-only", () => ({}));
vi.mock("./session", () => ({ readSessionToken: vi.fn(() => Promise.resolve("token-1")) }));
vi.mock("next/navigation", () => ({ redirect: vi.fn() }));

const day = { day: "2026-12-15", quantity: 20, cost: 6000, entries: [] };

describe("production API", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("asks for the production of a month", async () => {
    const month = { month: "2026-12", quantity: 0, cost: 0, days: [] };
    const fetchMock = vi.fn(() => Promise.resolve(Response.json(month)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(getProduction("2026-12")).resolves.toEqual(month);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/production?month=2026-12",
      expect.anything(),
    );
  });

  it("asks for the insights of a month", async () => {
    const insights = { month: "2026-12", quantity: 0, cost: 0, batches: 0, stock: { quantity: 0, value: 0 }, days: [] };
    const fetchMock = vi.fn(() => Promise.resolve(Response.json(insights)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(getProductionInsights("2026-12")).resolves.toEqual(insights);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/production/insights?month=2026-12",
      expect.anything(),
    );
  });

  it("asks for the insights of the chosen products only", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(Response.json({})));
    vi.stubGlobal("fetch", fetchMock);

    await getProductionInsights("2026-12", ["p-1"]);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/production/insights?month=2026-12&products=p-1",
      expect.anything(),
    );
  });

  it("replaces a day", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(Response.json(day)));
    vi.stubGlobal("fetch", fetchMock);
    const entries = [{ productId: "p-1", quantity: 20 }];

    await expect(saveProductionDay("2026-12-15", entries)).resolves.toEqual({ ok: true, day });
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/production/2026-12-15",
      expect.objectContaining({ method: "PUT", body: JSON.stringify({ entries }) }),
    );
  });

  it.each([
    {
      name: "an unknown product",
      response: Response.json({ code: "product-not-found" }, { status: 400 }),
      error: "product-not-found",
    },
    {
      name: "a future day",
      response: Response.json({ code: "production-date-in-future" }, { status: 400 }),
      error: "future",
    },
    { name: "another bad request", response: new Response("oops", { status: 400 }), error: "invalid" },
    { name: "a server error", response: new Response(null, { status: 500 }), error: "unavailable" },
  ])("explains $name", async ({ response, error }) => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(response)),
    );

    await expect(saveProductionDay("2026-12-15", [])).resolves.toEqual({ ok: false, error });
  });

  it("reports network failures as unavailable", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.reject(new TypeError("fetch failed"))),
    );

    await expect(saveProductionDay("2026-12-15", [])).resolves.toEqual({ ok: false, error: "unavailable" });
    await expect(getProduction("2026-12")).rejects.toBeInstanceOf(ApiUnavailableError);
  });
});
