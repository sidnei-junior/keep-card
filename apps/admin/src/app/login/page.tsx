import type { Metadata } from "next";

import { LoginForm } from "./login-form";

export const metadata: Metadata = {
  title: "Entrar · keep·card admin",
};

export default function LoginPage() {
  return (
    <main className="flex min-h-screen items-center justify-center px-6 py-12">
      <section className="flex w-full max-w-sm flex-col gap-6 rounded-card border border-line bg-surface p-8">
        <div className="flex flex-col gap-1">
          <span className="font-display text-2xl font-bold text-accent">keep·card</span>
          <h1 className="font-display text-3xl font-bold">Entrar no painel</h1>
          <p className="text-ink-muted">Acesso da equipe da loja.</p>
        </div>
        <LoginForm />
      </section>
    </main>
  );
}
