import { afterEach, describe, expect, it, vi } from "vitest";

import { fetchApiStatus } from "./api-health";

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("fetchApiStatus", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it.each([
    { name: "up when health is UP", fetch: () => Promise.resolve(jsonResponse({ status: "UP" })), expected: "up" },
    {
      name: "down when health is DOWN",
      fetch: () => Promise.resolve(jsonResponse({ status: "DOWN" })),
      expected: "down",
    },
    { name: "down on HTTP error", fetch: () => Promise.resolve(jsonResponse({}, 503)), expected: "down" },
    { name: "down when unreachable", fetch: () => Promise.reject(new TypeError("fetch failed")), expected: "down" },
  ])("$name", async ({ fetch, expected }) => {
    vi.stubGlobal("fetch", vi.fn(fetch));
    await expect(fetchApiStatus()).resolves.toBe(expected);
  });

  it("calls the actuator health endpoint", async () => {
    const fetchMock = vi.fn(() => Promise.resolve(jsonResponse({ status: "UP" })));
    vi.stubGlobal("fetch", fetchMock);

    await fetchApiStatus();

    expect(fetchMock).toHaveBeenCalledWith("http://localhost:8080/actuator/health", expect.anything());
  });
});
