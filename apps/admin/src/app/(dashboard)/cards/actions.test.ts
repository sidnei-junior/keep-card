import { revalidatePath } from "next/cache";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { ApiUnavailableError } from "@/lib/admin-api";
import { issueCard, searchCustomers } from "@/lib/cards-api";

import { findCustomers, issueCardAction } from "./actions";

vi.mock("@/lib/admin-api", () => ({
  ApiUnavailableError: class extends Error {},
}));
vi.mock("@/lib/cards-api", () => ({ issueCard: vi.fn(), searchCustomers: vi.fn() }));
vi.mock("next/cache", () => ({ revalidatePath: vi.fn() }));

const bia = { id: "c-2", name: "Bia", accountId: null, email: null, phone: null, anonymous: true };
const card = {
  id: "k-7",
  number: 7,
  issuedAt: "2026-11-30T15:00:00Z",
  stamps: 0,
  redeemed: 0,
  stampCapacity: 10,
  customer: bia,
};

function form(entries: Record<string, string | undefined>): FormData {
  const data = new FormData();
  for (const [key, value] of Object.entries(entries)) {
    if (value !== undefined) {
      data.set(key, value);
    }
  }
  return data;
}

describe("issueCardAction", () => {
  beforeEach(() => {
    vi.mocked(issueCard).mockReset();
    vi.mocked(revalidatePath).mockReset();
  });

  it.each([
    { name: "a new customer", fields: { customerName: " Bia " }, target: { customerName: "Bia" } },
    {
      name: "a new customer with a phone",
      fields: { customerName: "Bia", customerPhone: " (84) 99818-3984 " },
      target: { customerName: "Bia", customerPhone: "(84) 99818-3984" },
    },
    { name: "a chosen customer", fields: { customerId: "c-2", customerName: "" }, target: { customerId: "c-2" } },
  ])("issues to $name and returns the number", async ({ fields, target }) => {
    vi.mocked(issueCard).mockResolvedValue({ ok: true, card });

    const state = await issueCardAction({}, form(fields));

    expect(issueCard).toHaveBeenCalledWith(target);
    expect(state).toEqual({ issued: { number: 7, customerName: "Bia" } });
    expect(revalidatePath).toHaveBeenCalledWith("/cards");
  });

  it.each([
    { name: "no customer", fields: {}, error: "Informe o nome do cliente ou escolha um da lista." },
    { name: "a long name", fields: { customerName: "x".repeat(121) }, error: "Use até 120 caracteres." },
    {
      name: "a phone typed as the name",
      fields: { customerName: "99818-3984" },
      error: "Nenhum cliente encontrado. Para um cliente novo, digite o nome dele e o telefone no campo Telefone.",
    },
    {
      name: "a phone without area code",
      fields: { customerName: "Bia", customerPhone: "99818-3984" },
      error: "Informe o telefone com DDD, por exemplo (84) 99818-3984.",
    },
  ])("rejects $name without calling the API", async ({ fields, error }) => {
    const state = await issueCardAction({}, form(fields));

    expect(state.error).toBe(error);
    expect(issueCard).not.toHaveBeenCalled();
  });

  it.each([
    { error: "customer-not-found" as const, message: "Este cliente não existe mais. Busque de novo." },
    { error: "invalid" as const, message: "Confira o cliente e tente de novo." },
    { error: "unavailable" as const, message: "Não foi possível conectar à API. Tente de novo em instantes." },
  ])("explains $error and keeps the name", async ({ error, message }) => {
    vi.mocked(issueCard).mockResolvedValue({ ok: false, error });

    const state = await issueCardAction({}, form({ customerName: "Bia" }));

    expect(state).toEqual({ customerName: "Bia", error: message });
    expect(revalidatePath).not.toHaveBeenCalled();
  });
});

describe("findCustomers", () => {
  beforeEach(() => {
    vi.mocked(searchCustomers).mockReset();
  });

  it("searches with the trimmed query", async () => {
    vi.mocked(searchCustomers).mockResolvedValue([bia]);

    await expect(findCustomers(" bi ")).resolves.toEqual([bia]);
    expect(searchCustomers).toHaveBeenCalledWith("bi");
  });

  it.each(["", "b", " b "])("skips short query %j", async (query) => {
    await expect(findCustomers(query)).resolves.toEqual([]);
    expect(searchCustomers).not.toHaveBeenCalled();
  });

  it("returns nothing while the API is unavailable", async () => {
    vi.mocked(searchCustomers).mockRejectedValue(new ApiUnavailableError());

    await expect(findCustomers("bia")).resolves.toEqual([]);
  });

  it("rethrows other errors such as redirects", async () => {
    vi.mocked(searchCustomers).mockRejectedValue(new Error("redirect:/login"));

    await expect(findCustomers("bia")).rejects.toThrow("redirect:/login");
  });
});
