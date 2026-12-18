import { afterEach, describe, expect, it, vi } from "vitest";

import { ApiUnavailableError } from "./admin-api";
import { getSalesSummary } from "./insights-api";

vi.mock("server-only", () => ({}));
vi.mock("./session", () => ({ readSessionToken: vi.fn(() => Promise.resolve("token-1")) }));
vi.mock("next/navigation", () => ({ redirect: vi.fn() }));

describe("insights API", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("asks for the sales of a month", async () => {
    const summary = { month: "2026-12", quantity: 0 };
    const fetchMock = vi.fn(() => Promise.resolve(Response.json(summary)));
    vi.stubGlobal("fetch", fetchMock);

    await expect(getSalesSummary("2026-12")).resolves.toEqual(summary);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/insights/sales?month=2026-12",
      expect.anything(),
    );
  });

  it("asks for the chosen products only", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(Response.json({})));
    vi.stubGlobal("fetch", fetchMock);

    await getSalesSummary("2026-12", ["p-1", "p-2"]);
    expect(fetchMock).toHaveBeenCalledWith(
      "http://localhost:8080/api/admin/insights/sales?month=2026-12&products=p-1,p-2",
      expect.anything(),
    );
  });

  it("reports failures as an unavailable API", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(() => Promise.resolve(Response.json({}, { status: 500 }))),
    );

    await expect(getSalesSummary("2026-12")).rejects.toBeInstanceOf(ApiUnavailableError);
  });
});
