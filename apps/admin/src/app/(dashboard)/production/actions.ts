"use server";

import { revalidatePath } from "next/cache";

import { type SaveProductionError, saveProductionDay } from "@/lib/production-api";
import { type QuantityErrors, readQuantities } from "@/lib/production";

export type ProductionFormState = {
  values?: Record<string, string>;
  errors?: QuantityErrors;
  error?: string;
  saved?: { day: string; quantity: number; cost: number };
};

const saveMessages: Record<SaveProductionError, string> = {
  invalid: "Confira as quantidades e tente de novo.",
  "product-not-found": "Um dos produtos não existe mais. Recarregue a página.",
  future: "Não dá para anotar a produção de um dia que ainda não chegou.",
  unavailable: "Não foi possível conectar à API. Tente de novo em instantes.",
};

export async function saveProductionAction(
  _previous: ProductionFormState,
  formData: FormData,
): Promise<ProductionFormState> {
  const day = String(formData.get("day") ?? "");
  const productIds = formData.getAll("productId").map(String);
  const { entries, values, errors } = readQuantities(formData, productIds);
  if (!entries) {
    return { values, errors };
  }
  const result = await saveProductionDay(day, entries);
  if (!result.ok) {
    return { values, error: saveMessages[result.error] };
  }
  revalidatePath("/production");
  const { quantity, cost } = result.day;
  return { values, saved: { day, quantity, cost } };
}
