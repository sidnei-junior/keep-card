import { beforeEach, describe, expect, it, vi } from "vitest";

import { clearSession, readSessionToken, saveSession } from "./session";
import { sessionCookieName } from "./session-cookie";

const store = { get: vi.fn(), set: vi.fn(), delete: vi.fn() };

vi.mock("next/headers", () => ({ cookies: () => Promise.resolve(store) }));

describe("session cookie", () => {
  beforeEach(() => {
    store.get.mockReset();
    store.set.mockReset();
    store.delete.mockReset();
  });

  it("reads the token", async () => {
    store.get.mockReturnValue({ value: "token-1" });

    await expect(readSessionToken()).resolves.toBe("token-1");
    expect(store.get).toHaveBeenCalledWith(sessionCookieName);
  });

  it("saves the token in an httpOnly cookie that expires with it", async () => {
    const expiresAt = new Date("2026-12-01T00:00:00Z");

    await saveSession("token-1", expiresAt);

    expect(store.set).toHaveBeenCalledWith(
      sessionCookieName,
      "token-1",
      expect.objectContaining({ httpOnly: true, sameSite: "lax", path: "/", expires: expiresAt }),
    );
  });

  it("clears the cookie", async () => {
    await clearSession();

    expect(store.delete).toHaveBeenCalledWith(sessionCookieName);
  });
});
