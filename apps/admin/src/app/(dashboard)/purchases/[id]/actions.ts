"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";

import { purchaseMessages, readPurchaseForm, todayInStore, validatePurchase } from "@/lib/purchase-form";
import {
  cancelPurchase,
  checkPayment,
  editPurchase,
  type PaymentStatus,
  type PurchaseResult,
} from "@/lib/purchases-api";

export type ChangePurchaseState = { error?: string };

function finish(result: PurchaseResult): ChangePurchaseState {
  if (!result.ok) {
    return { error: purchaseMessages[result.error] };
  }
  revalidatePath("/purchases");
  revalidatePath("/cards");
  redirect("/purchases");
}

export async function editPurchaseAction(
  id: string,
  _previous: ChangePurchaseState,
  formData: FormData,
): Promise<ChangePurchaseState> {
  const { input, error } = validatePurchase(readPurchaseForm(formData), todayInStore());
  if (!input) {
    return { error };
  }
  return finish(await editPurchase(id, { purchasedOn: input.purchasedOn, items: input.items }));
}

export async function cancelPurchaseAction(id: string): Promise<ChangePurchaseState> {
  return finish(await cancelPurchase(id));
}

export async function checkPaymentAction(id: string, payment: PaymentStatus): Promise<ChangePurchaseState> {
  const result = await checkPayment(id, payment);
  if (!result.ok) {
    return { error: purchaseMessages[result.error] };
  }
  revalidatePath("/purchases");
  revalidatePath(`/purchases/${id}`);
  return {};
}
