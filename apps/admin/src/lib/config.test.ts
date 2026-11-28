import { afterEach, describe, expect, it, vi } from "vitest";

import { apiBaseUrl } from "./config";

describe("apiBaseUrl", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it.each([
    { name: "defaults to the local API", value: undefined, expected: "http://localhost:8080" },
    { name: "uses API_BASE_URL when set", value: "https://api.example.test", expected: "https://api.example.test" },
  ])("$name", ({ value, expected }) => {
    vi.stubEnv("API_BASE_URL", value);
    expect(apiBaseUrl()).toBe(expected);
  });
});
