import { revalidatePath } from "next/cache";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { cancelRedemption, getRewards, redeemReward } from "@/lib/redemptions-api";

import { cancelRedemptionAction, loadRewardsAction, redeemAction } from "./actions";

vi.mock("@/lib/redemptions-api", () => ({
  cancelRedemption: vi.fn(),
  getRewards: vi.fn(),
  redeemReward: vi.fn(),
}));
vi.mock("next/cache", () => ({ revalidatePath: vi.fn() }));

const isabel = { id: "c-1", name: "Isabel", accountId: "a-1", email: "isa@example.com", phone: null, anonymous: false };
const cards = [{ id: "k-1", number: 1, stamps: 1000, redeemed: 1000, stampCapacity: 10 }];

function form(fields: Partial<Record<string, string>>): FormData {
  const data = new FormData();
  Object.entries(fields).forEach(([key, value]) => data.append(key, value ?? ""));
  return data;
}

describe("redemption actions", () => {
  beforeEach(() => {
    vi.mocked(redeemReward).mockReset();
    vi.mocked(cancelRedemption).mockReset();
    vi.mocked(revalidatePath).mockReset();
  });

  it("loads the rewards or explains why not", async () => {
    vi.mocked(getRewards).mockResolvedValueOnce({ ok: true, value: { available: 50, rewards: [] } });
    await expect(loadRewardsAction("c-1")).resolves.toEqual({ rewards: { available: 50, rewards: [] } });

    vi.mocked(getRewards).mockResolvedValueOnce({ ok: false, error: "customer-not-linked" });
    await expect(loadRewardsAction("c-9")).resolves.toEqual({
      error: "Só clientes com conta podem resgatar. Vincule uma conta ao card dele primeiro.",
    });
  });

  it("redeems and reports the cards", async () => {
    vi.mocked(redeemReward).mockResolvedValue({
      ok: true,
      value: {
        redemption: {
          id: "r-1",
          customer: isabel,
          productId: "p-2",
          productName: "Picolé",
          cost: 1000,
          status: "ACTIVE",
          createdAt: "",
          updatedAt: "",
        },
        cards,
      },
    });

    await expect(redeemAction({}, form({ customerId: "c-1", productId: "p-2" }))).resolves.toEqual({
      redeemed: { customerName: "Isabel", productName: "Picolé", cost: 1000, cards },
    });
    expect(redeemReward).toHaveBeenCalledWith("c-1", "p-2");
    expect(revalidatePath).toHaveBeenCalledWith("/redemptions");
  });

  it.each([
    { fields: {}, error: "Escolha o cliente." },
    { fields: { customerId: "c-1" }, error: "Escolha o prêmio." },
  ])("asks for what is missing: $error", async ({ fields, error }) => {
    await expect(redeemAction({}, form(fields))).resolves.toEqual({ error });
    expect(redeemReward).not.toHaveBeenCalled();
  });

  it("explains a refused redemption", async () => {
    vi.mocked(redeemReward).mockResolvedValue({ ok: false, error: "insufficient-stamps" });

    await expect(redeemAction({}, form({ customerId: "c-1", productId: "p-2" }))).resolves.toEqual({
      error: "O cliente não tem carimbos suficientes para este prêmio.",
    });
  });

  it("cancels or explains why not", async () => {
    vi.mocked(cancelRedemption).mockResolvedValueOnce({ ok: false, error: "cancelled" });
    await expect(cancelRedemptionAction("r-1")).resolves.toEqual({ error: "Este resgate já foi cancelado." });
    expect(revalidatePath).not.toHaveBeenCalled();

    vi.mocked(cancelRedemption).mockResolvedValueOnce({ ok: true, value: { redemption: {} as never, cards } });
    await expect(cancelRedemptionAction("r-1")).resolves.toEqual({});
    expect(revalidatePath).toHaveBeenCalledWith("/cards");
  });
});
