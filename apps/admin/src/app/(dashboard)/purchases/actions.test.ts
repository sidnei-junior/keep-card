import { revalidatePath } from "next/cache";
import { beforeEach, describe, expect, it, vi } from "vitest";

import type * as PurchaseForm from "@/lib/purchase-form";
import { registerPurchase } from "@/lib/purchases-api";

import { registerPurchaseAction } from "./actions";

vi.mock("@/lib/purchases-api", () => ({ registerPurchase: vi.fn() }));
vi.mock("next/cache", () => ({ revalidatePath: vi.fn() }));
vi.mock("@/lib/purchase-form", async (importOriginal) => ({
  ...(await importOriginal<typeof PurchaseForm>()),
  todayInStore: () => "2026-12-04",
}));

const bia = { id: "c-9", name: "Bia", accountId: null, email: null, phone: null, anonymous: true };

function form(fields: [string, string][]): FormData {
  const data = new FormData();
  fields.forEach(([key, value]) => data.append(key, value));
  return data;
}

const valid = form([
  ["customerId", "c-9"],
  ["purchasedOn", "2026-12-04"],
  ["productId", "p-1"],
  ["quantity", "3"],
]);

describe("registerPurchaseAction", () => {
  beforeEach(() => {
    vi.mocked(registerPurchase).mockReset();
    vi.mocked(revalidatePath).mockReset();
  });

  it("registers and reports where the stamps landed", async () => {
    const cards = [
      { id: "k-1", number: 1, stamps: 1000, redeemed: 0, stampCapacity: 10 },
      { id: "k-4", number: 4, stamps: 110, redeemed: 0, stampCapacity: 10 },
    ];
    vi.mocked(registerPurchase).mockResolvedValue({
      ok: true,
      outcome: {
        purchase: {
          id: "u-1",
          customer: bia,
          purchasedOn: "2026-12-04",
          status: "ACTIVE",
          paymentStatus: "UNCHECKED",
          paidAt: null,
          items: [],
          total: 900,
          stamps: 210,
          createdAt: "",
          updatedAt: "",
        },
        cards,
      },
    });

    const state = await registerPurchaseAction({}, valid);

    expect(registerPurchase).toHaveBeenCalledWith({
      customerId: "c-9",
      purchasedOn: "2026-12-04",
      items: [{ productId: "p-1", quantity: 3 }],
    });
    expect(state).toEqual({ registered: { customerName: "Bia", stamps: 210, cards } });
    expect(revalidatePath).toHaveBeenCalledWith("/purchases");
    expect(revalidatePath).toHaveBeenCalledWith("/cards");
  });

  it("explains invalid forms without calling the API", async () => {
    const state = await registerPurchaseAction({}, form([["customerId", "c-9"]]));

    expect(state).toEqual({ error: "Adicione pelo menos um produto." });
    expect(registerPurchase).not.toHaveBeenCalled();
  });

  it.each([
    { error: "product-unavailable" as const, message: "Um dos produtos foi desativado. Remova-o e tente de novo." },
    { error: "unavailable" as const, message: "Não foi possível conectar à API. Tente de novo em instantes." },
  ])("explains $error from the API", async ({ error, message }) => {
    vi.mocked(registerPurchase).mockResolvedValue({ ok: false, error });

    await expect(registerPurchaseAction({}, valid)).resolves.toEqual({ error: message });
    expect(revalidatePath).not.toHaveBeenCalled();
  });
});
