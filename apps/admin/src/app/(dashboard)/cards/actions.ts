"use server";

import { revalidatePath } from "next/cache";

import { ApiUnavailableError } from "@/lib/admin-api";
import { type CardOwner, type IssueError, issueCard, searchCustomers } from "@/lib/cards-api";

export type IssueCardState = {
  customerName?: string;
  customerPhone?: string;
  error?: string;
  issued?: { number: number; customerName: string };
};

const maxNameLength = 120;
const minQueryLength = 2;
const minPhoneDigits = 10;
const maxPhoneDigits = 13;
const letter = /\p{L}/u;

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

function newCustomerError(customerName: string, customerPhone: string): string | undefined {
  if (!customerName) {
    return "Informe o nome do cliente ou escolha um da lista.";
  }
  if (customerName.length > maxNameLength) {
    return `Use até ${maxNameLength} caracteres.`;
  }
  if (!letter.test(customerName)) {
    return "Nenhum cliente encontrado. Para um cliente novo, digite o nome dele e o telefone no campo Telefone.";
  }
  const phoneDigits = customerPhone.replace(/\D/gu, "").length;
  if (customerPhone && (phoneDigits < minPhoneDigits || phoneDigits > maxPhoneDigits)) {
    return "Informe o telefone com DDD, por exemplo (84) 99818-3984.";
  }
  return undefined;
}

export async function issueCardAction(_previous: IssueCardState, formData: FormData): Promise<IssueCardState> {
  const customerId = String(formData.get("customerId") ?? "");
  const customerName = String(formData.get("customerName") ?? "").trim();
  const customerPhone = String(formData.get("customerPhone") ?? "").trim();
  if (!customerId) {
    const error = newCustomerError(customerName, customerPhone);
    if (error) {
      return { ...(customerName && { customerName }), ...(customerPhone && { customerPhone }), error };
    }
  }

  const result = await issueCard(
    customerId ? { customerId } : { customerName, ...(customerPhone && { customerPhone }) },
  );
  if (!result.ok) {
    return { customerName, ...(customerPhone && { customerPhone }), error: issueMessages[result.error] };
  }

  revalidatePath("/cards");
  return { issued: { number: result.card.number, customerName: result.card.customer.name } };
}
