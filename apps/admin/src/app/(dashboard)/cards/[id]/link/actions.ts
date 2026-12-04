"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";

import { type LinkError, linkCustomer } from "@/lib/cards-api";

export type LinkAccountState = { error?: string };

const linkMessages: Record<LinkError, string> = {
  "already-linked": "Este cliente já tem conta. Volte para a lista de cards.",
  "not-found": "Cliente ou conta não existe mais. Busque de novo.",
  unavailable: "Não foi possível conectar à API. Tente de novo em instantes.",
};

export async function linkAccountAction(
  customerId: string,
  _previous: LinkAccountState,
  formData: FormData,
): Promise<LinkAccountState> {
  const accountId = String(formData.get("accountId") ?? "");
  if (!accountId) {
    return { error: "Escolha a conta na lista." };
  }

  const result = await linkCustomer(customerId, accountId);
  if (!result.ok) {
    return { error: linkMessages[result.error] };
  }

  revalidatePath("/cards");
  redirect("/cards");
}
