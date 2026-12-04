"use server";

import { revalidatePath } from "next/cache";

import type { CardState } from "@/lib/purchases-api";
import { cancelRedemption, getRewards, type RedemptionError, redeemReward, type Rewards } from "@/lib/redemptions-api";

const messages: Record<RedemptionError, string> = {
  "customer-not-found": "Este cliente não existe mais. Busque de novo.",
  "customer-not-linked": "Só clientes com conta podem resgatar. Vincule uma conta ao card dele primeiro.",
  "reward-unavailable": "Este prêmio não está mais disponível. Escolha outro.",
  "insufficient-stamps": "O cliente não tem carimbos suficientes para este prêmio.",
  "not-found": "Este resgate não existe mais.",
  cancelled: "Este resgate já foi cancelado.",
  unavailable: "Não foi possível conectar à API. Tente de novo em instantes.",
};

export type RewardsState = { rewards?: Rewards; error?: string };

export async function loadRewardsAction(customerId: string): Promise<RewardsState> {
  const result = await getRewards(customerId);
  return result.ok ? { rewards: result.value } : { error: messages[result.error] };
}

export type RedeemState = {
  error?: string;
  redeemed?: { customerName: string; productName: string; cost: number; cards: CardState[] };
};

export async function redeemAction(_previous: RedeemState, formData: FormData): Promise<RedeemState> {
  const customerId = String(formData.get("customerId") ?? "");
  const productId = String(formData.get("productId") ?? "");
  if (!customerId) {
    return { error: "Escolha o cliente." };
  }
  if (!productId) {
    return { error: "Escolha o prêmio." };
  }
  const result = await redeemReward(customerId, productId);
  if (!result.ok) {
    return { error: messages[result.error] };
  }
  revalidatePath("/redemptions");
  revalidatePath("/cards");
  const { redemption, cards } = result.value;
  return {
    redeemed: {
      customerName: redemption.customer.name,
      productName: redemption.productName,
      cost: redemption.cost,
      cards,
    },
  };
}

export type CancelRedemptionState = { error?: string };

export async function cancelRedemptionAction(id: string): Promise<CancelRedemptionState> {
  const result = await cancelRedemption(id);
  if (!result.ok) {
    return { error: messages[result.error] };
  }
  revalidatePath("/redemptions");
  revalidatePath("/cards");
  return {};
}
