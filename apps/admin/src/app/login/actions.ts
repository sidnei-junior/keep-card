"use server";

import { redirect } from "next/navigation";

import { type LoginError, logInAdmin } from "@/lib/auth-api";
import { loginPath } from "@/lib/auth";
import { homePath } from "@/lib/routes";
import { clearSession, saveSession } from "@/lib/session";

export type LoginState = { error?: string; email?: string };

const messages: Record<LoginError | "missing-fields", string> = {
  "missing-fields": "Informe e-mail e senha.",
  "invalid-credentials": "E-mail ou senha incorretos.",
  "not-admin": "Esta conta não tem acesso ao painel.",
  unavailable: "Não foi possível conectar à API. Tente de novo em instantes.",
};

export async function logIn(_previous: LoginState, formData: FormData): Promise<LoginState> {
  const email = String(formData.get("email") ?? "").trim();
  const password = String(formData.get("password") ?? "");
  if (!email || !password) {
    return { error: messages["missing-fields"], email };
  }

  const result = await logInAdmin(email, password);
  if (!result.ok) {
    return { error: messages[result.error], email };
  }

  await saveSession(result.accessToken, result.expiresAt);
  redirect(homePath);
}

export async function logOut(): Promise<void> {
  await clearSession();
  redirect(loginPath);
}
