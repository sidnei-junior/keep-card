import { beforeEach, describe, expect, it, vi } from "vitest";

import { logInAdmin } from "@/lib/auth-api";
import { clearSession, saveSession } from "@/lib/session";

import { logIn, logOut } from "./actions";

vi.mock("@/lib/auth-api", () => ({ logInAdmin: vi.fn() }));
vi.mock("@/lib/session", () => ({ saveSession: vi.fn(), clearSession: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

function form(fields: Record<string, string>): FormData {
  const data = new FormData();
  Object.entries(fields).forEach(([key, value]) => data.set(key, value));
  return data;
}

describe("logIn action", () => {
  beforeEach(() => {
    vi.mocked(logInAdmin).mockReset();
    vi.mocked(saveSession).mockReset();
  });

  it("asks for both fields without calling the API", async () => {
    await expect(logIn({}, form({ email: "admin@store.test" }))).resolves.toEqual({
      error: "Informe e-mail e senha.",
      email: "admin@store.test",
    });
    expect(logInAdmin).not.toHaveBeenCalled();
  });

  it.each([
    { error: "invalid-credentials" as const, message: "E-mail ou senha incorretos." },
    { error: "not-admin" as const, message: "Esta conta não tem acesso ao painel." },
    { error: "unavailable" as const, message: "Não foi possível conectar à API. Tente de novo em instantes." },
  ])("shows a message for $error", async ({ error, message }) => {
    vi.mocked(logInAdmin).mockResolvedValue({ ok: false, error });

    await expect(logIn({}, form({ email: " admin@store.test ", password: "x" }))).resolves.toEqual({
      error: message,
      email: "admin@store.test",
    });
    expect(saveSession).not.toHaveBeenCalled();
  });

  it("saves the session and opens the purchases", async () => {
    const expiresAt = new Date("2026-12-01T00:00:00Z");
    vi.mocked(logInAdmin).mockResolvedValue({
      ok: true,
      accessToken: "token-1",
      expiresAt,
      account: { id: "a-1", name: "Admin", email: "admin@store.test", role: "ADMIN" },
    });

    await expect(logIn({}, form({ email: "admin@store.test", password: "secret" }))).rejects.toThrow(
      "redirect:/purchases",
    );
    expect(saveSession).toHaveBeenCalledWith("token-1", expiresAt);
  });
});

describe("logOut action", () => {
  it("clears the session and goes to login", async () => {
    await expect(logOut()).rejects.toThrow("redirect:/login");
    expect(clearSession).toHaveBeenCalled();
  });
});
