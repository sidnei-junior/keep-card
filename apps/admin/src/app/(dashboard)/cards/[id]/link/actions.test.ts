import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { linkCustomer } from "@/lib/cards-api";

import { linkAccountAction } from "./actions";

vi.mock("@/lib/cards-api", () => ({ linkCustomer: vi.fn() }));
vi.mock("next/cache", () => ({ revalidatePath: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

function form(accountId?: string): FormData {
  const data = new FormData();
  if (accountId) {
    data.set("accountId", accountId);
  }
  return data;
}

describe("linkAccountAction", () => {
  beforeEach(() => {
    vi.mocked(linkCustomer).mockReset();
    vi.mocked(revalidatePath).mockReset();
  });

  it("links and goes back to the cards", async () => {
    vi.mocked(linkCustomer).mockResolvedValue({
      ok: true,
      customer: { id: "c-9", name: "Bia", accountId: "a-7", email: "bia@example.com", phone: null, anonymous: false },
    });

    await expect(linkAccountAction("c-9", {}, form("a-7"))).rejects.toThrow("redirect:/cards");
    expect(linkCustomer).toHaveBeenCalledWith("c-9", "a-7");
    expect(revalidatePath).toHaveBeenCalledWith("/cards");
    expect(redirect).toHaveBeenCalledWith("/cards");
  });

  it("asks for an account before calling the API", async () => {
    await expect(linkAccountAction("c-9", {}, form())).resolves.toEqual({ error: "Escolha a conta na lista." });
    expect(linkCustomer).not.toHaveBeenCalled();
  });

  it.each([
    { error: "already-linked" as const, message: "Este cliente já tem conta. Volte para a lista de cards." },
    { error: "not-found" as const, message: "Cliente ou conta não existe mais. Busque de novo." },
    { error: "unavailable" as const, message: "Não foi possível conectar à API. Tente de novo em instantes." },
  ])("explains $error", async ({ error, message }) => {
    vi.mocked(linkCustomer).mockResolvedValue({ ok: false, error });

    await expect(linkAccountAction("c-9", {}, form("a-7"))).resolves.toEqual({ error: message });
    expect(revalidatePath).not.toHaveBeenCalled();
  });
});
