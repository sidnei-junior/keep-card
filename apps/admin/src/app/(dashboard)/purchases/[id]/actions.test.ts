import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { beforeEach, describe, expect, it, vi } from "vitest";

import type * as PurchaseForm from "@/lib/purchase-form";
import { cancelPurchase, editPurchase } from "@/lib/purchases-api";

import { cancelPurchaseAction, editPurchaseAction } from "./actions";

vi.mock("@/lib/purchases-api", () => ({ editPurchase: vi.fn(), cancelPurchase: vi.fn() }));
vi.mock("next/cache", () => ({ revalidatePath: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));
vi.mock("@/lib/purchase-form", async (importOriginal) => ({
  ...(await importOriginal<typeof PurchaseForm>()),
  todayInStore: () => "2026-12-04",
}));

const done = { ok: true as const, outcome: { purchase: {} as never, cards: [] } };

function form(fields: [string, string][]): FormData {
  const data = new FormData();
  fields.forEach(([key, value]) => data.append(key, value));
  return data;
}

describe("purchase change actions", () => {
  beforeEach(() => {
    vi.mocked(editPurchase).mockReset();
    vi.mocked(cancelPurchase).mockReset();
    vi.mocked(revalidatePath).mockReset();
  });

  it("saves the corrected purchase and goes back to the list", async () => {
    vi.mocked(editPurchase).mockResolvedValue(done);
    const fields = form([
      ["customerId", "c-9"],
      ["purchasedOn", "2026-12-02"],
      ["productId", "p-1"],
      ["quantity", "2"],
    ]);

    await expect(editPurchaseAction("u-1", {}, fields)).rejects.toThrow("redirect:/purchases");
    expect(editPurchase).toHaveBeenCalledWith("u-1", {
      purchasedOn: "2026-12-02",
      items: [{ productId: "p-1", quantity: 2 }],
    });
    expect(revalidatePath).toHaveBeenCalledWith("/cards");
    expect(redirect).toHaveBeenCalledWith("/purchases");
  });

  it("explains invalid edits without calling the API", async () => {
    await expect(editPurchaseAction("u-1", {}, form([["customerId", "c-9"]]))).resolves.toEqual({
      error: "Adicione pelo menos um produto.",
    });
    expect(editPurchase).not.toHaveBeenCalled();
  });

  it("cancels and goes back to the list", async () => {
    vi.mocked(cancelPurchase).mockResolvedValue(done);

    await expect(cancelPurchaseAction("u-1")).rejects.toThrow("redirect:/purchases");
    expect(cancelPurchase).toHaveBeenCalledWith("u-1");
  });

  it("explains why a purchase cannot change", async () => {
    vi.mocked(cancelPurchase).mockResolvedValue({ ok: false, error: "negative-balance" });

    await expect(cancelPurchaseAction("u-1")).resolves.toEqual({
      error: "O cliente já usou esses carimbos em um resgate, então a compra não pode mudar assim.",
    });
    expect(revalidatePath).not.toHaveBeenCalled();
  });
});
