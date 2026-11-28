import { beforeEach, describe, expect, it, vi } from "vitest";

import { requireAdmin } from "./auth";
import { fetchAccount } from "./auth-api";
import { readSessionToken } from "./session";

vi.mock("./session", () => ({ readSessionToken: vi.fn() }));
vi.mock("./auth-api", () => ({ fetchAccount: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

const admin = { id: "a-1", name: "Admin", email: "admin@store.test", role: "ADMIN" as const };

describe("requireAdmin", () => {
  beforeEach(() => {
    vi.mocked(readSessionToken).mockReset();
    vi.mocked(fetchAccount).mockReset();
  });

  it("returns the admin for a valid admin session", async () => {
    vi.mocked(readSessionToken).mockResolvedValue("token-1");
    vi.mocked(fetchAccount).mockResolvedValue(admin);

    await expect(requireAdmin()).resolves.toEqual(admin);
    expect(fetchAccount).toHaveBeenCalledWith("token-1");
  });

  it.each([
    { name: "no cookie", token: undefined, account: undefined },
    { name: "token rejected by the API", token: "expired", account: undefined },
    { name: "customer account", token: "token-2", account: { ...admin, role: "CUSTOMER" as const } },
  ])("redirects to login with $name", async ({ token, account }) => {
    vi.mocked(readSessionToken).mockResolvedValue(token);
    vi.mocked(fetchAccount).mockResolvedValue(account);

    await expect(requireAdmin()).rejects.toThrow("redirect:/login");
  });
});
