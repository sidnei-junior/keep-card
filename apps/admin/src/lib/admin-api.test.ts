import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { adminGetJson, ApiUnavailableError } from "./admin-api";
import { listCards } from "./cards-api";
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
