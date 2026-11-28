"use client";

import { useActionState } from "react";

import { type LoginState, logIn } from "./actions";

const initialState: LoginState = {};

export function LoginForm() {
  const [state, formAction, pending] = useActionState(logIn, initialState);

  return (
    <form action={formAction} className="flex flex-col gap-4">
      <label className="flex flex-col gap-1.5 font-bold">
        E-mail
        <input
          name="email"
          type="email"
          autoComplete="username"
          required
          defaultValue={state.email}
          className="min-h-11 rounded-xl border border-line bg-surface px-3 font-normal"
        />
      </label>
      <label className="flex flex-col gap-1.5 font-bold">
        Senha
        <input
          name="password"
          type="password"
          autoComplete="current-password"
          required
          className="min-h-11 rounded-xl border border-line bg-surface px-3 font-normal"
        />
      </label>
      {state.error ? (
        <p role="alert" className="font-bold text-alert">
          {state.error}
        </p>
      ) : null}
      <button
        type="submit"
        disabled={pending}
        className="min-h-12 rounded-full bg-accent px-6 font-extrabold text-on-accent hover:bg-accent-strong disabled:opacity-60"
      >
        {pending ? "Entrando…" : "Entrar"}
      </button>
    </form>
  );
}
