"use server";

import { revalidatePath } from "next/cache";

import { ApiUnavailableError } from "@/lib/admin-api";
import { type CardOwner, type IssueError, issueCard, searchCustomers } from "@/lib/cards-api";

export type IssueCardState = {
  customerName?: string;
  error?: string;
  issued?: { number: number; customerName: string };
};

const maxNameLength = 120;
const minQueryLength = 2;

const issueMessages: Record<IssueError, string> = {
  "customer-not-found": "Este cliente não existe mais. Busque de novo.",
  invalid: "Confira o cliente e tente de novo.",
  unavailable: "Não foi possível conectar à API. Tente de novo em instantes.",
};

export async function findCustomers(query: string): Promise<CardOwner[]> {
  if (query.trim().length < minQueryLength) {
    return [];
  }
  try {
    return await searchCustomers(query.trim());
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return [];
    }
    throw error;
  }
}

export async function issueCardAction(_previous: IssueCardState, formData: FormData): Promise<IssueCardState> {
  const customerId = String(formData.get("customerId") ?? "");
  const customerName = String(formData.get("customerName") ?? "").trim();
  if (!customerId) {
    if (!customerName) {
      return { error: "Informe o nome do cliente ou escolha um da lista." };
    }
    if (customerName.length > maxNameLength) {
      return { customerName, error: `Use até ${maxNameLength} caracteres.` };
    }
  }

  const result = await issueCard(customerId ? { customerId } : { customerName });
  if (!result.ok) {
    return { customerName, error: issueMessages[result.error] };
  }

  revalidatePath("/cards");
  return { issued: { number: result.card.number, customerName: result.card.customer.name } };
}
