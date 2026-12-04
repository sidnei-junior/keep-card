"use server";

import { revalidatePath } from "next/cache";

import { purchaseMessages, readPurchaseForm, todayInStore, validatePurchase } from "@/lib/purchase-form";
import { type CardState, registerPurchase } from "@/lib/purchases-api";

export type RegisterPurchaseState = {
  error?: string;
  registered?: { customerName: string; stamps: number; cards: CardState[] };
};

export async function registerPurchaseAction(
  _previous: RegisterPurchaseState,
  formData: FormData,
): Promise<RegisterPurchaseState> {
  const { input, error } = validatePurchase(readPurchaseForm(formData), todayInStore());
  if (!input) {
    return { error };
  }

  const result = await registerPurchase(input);
  if (!result.ok) {
    return { error: purchaseMessages[result.error] };
  }

  revalidatePath("/purchases");
  revalidatePath("/cards");
  const { purchase, cards } = result.outcome;
  return { registered: { customerName: purchase.customer.name, stamps: purchase.stamps, cards } };
}
