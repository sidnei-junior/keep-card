"use client";

import Link from "next/link";
import { useActionState, useId, useState } from "react";

import { linkAccountAction, type LinkAccountState } from "@/app/(dashboard)/cards/[id]/link/actions";
import type { CardOwner } from "@/lib/cards-api";

import {
  inputClass,
  ownerDetail,
  primaryButtonClass,
  secondaryButtonClass,
  useCustomerSearch,
} from "./customer-search";

type Account = CardOwner & { accountId: string };

/** One entry per account: an account can own several customers, and its own customer shares the account id. */
function accountsAmong(customers: CardOwner[]): Account[] {
  const byAccount = new Map<string, Account>();
  for (const customer of customers) {
    const { accountId } = customer;
    if (customer.anonymous || !accountId) {
      continue;
    }
    if (!byAccount.has(accountId) || customer.id === accountId) {
      byAccount.set(accountId, { ...customer, accountId });
    }
  }
  return [...byAccount.values()];
}

export function LinkAccountForm({ customer }: { customer: CardOwner }) {
  const [state, formAction, pending] = useActionState<LinkAccountState, FormData>(
    linkAccountAction.bind(null, customer.id),
    {},
  );
  const [query, setQuery] = useState("");
  const [selected, setSelected] = useState<Account | undefined>();
  const accounts = accountsAmong(useCustomerSearch(query, !selected));
  const inputId = useId();
  const errorId = useId();

  return (
    <form action={formAction} noValidate className="flex max-w-xl flex-col gap-5">
      {selected ? (
        <div className="flex flex-col gap-3 rounded-card border border-line bg-surface p-4">
          <input type="hidden" name="accountId" value={selected.accountId} />
          <p>
            Os cards de <strong>{customer.name}</strong> passam a contar para a conta de{" "}
            <strong>{selected.name}</strong> <span className="text-ink-muted">({ownerDetail(selected)})</span>.
          </p>
          <p className="font-bold">O vínculo é definitivo e não pode ser desfeito.</p>
          <button
            type="button"
            onClick={() => setSelected(undefined)}
            className="self-start font-bold text-accent underline hover:text-accent-strong"
          >
            Trocar conta
          </button>
        </div>
      ) : (
        <div className="flex flex-col gap-1.5">
          <label htmlFor={inputId} className="font-bold">
            Buscar conta
          </label>
          <input
            id={inputId}
            autoComplete="off"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            aria-describedby={state.error ? errorId : undefined}
            className={inputClass}
          />
          <span className="text-sm text-ink-muted">Busque o cliente com conta por nome, e-mail ou telefone.</span>
          {accounts.length > 0 ? (
            <ul aria-label="Contas encontradas" className="mt-2 flex flex-col gap-2">
              {accounts.map((account) => (
                <li key={account.accountId}>
                  <button
                    type="button"
                    onClick={() => setSelected(account)}
                    className="flex min-h-11 w-full items-center justify-between gap-3 rounded-xl border border-line bg-surface px-3 text-left hover:border-accent"
                  >
                    <span className="font-bold">{account.name}</span>
                    <span className="text-sm text-ink-muted">{ownerDetail(account)}</span>
                  </button>
                </li>
              ))}
            </ul>
          ) : null}
        </div>
      )}
      {state.error ? (
        <p id={errorId} role="alert" className="font-bold text-alert">
          {state.error}
        </p>
      ) : null}
      <div className="flex flex-wrap gap-3">
        <button type="submit" disabled={pending || !selected} className={primaryButtonClass}>
          {pending ? "Vinculando…" : "Vincular conta"}
        </button>
        <Link href="/cards" className={secondaryButtonClass}>
          Cancelar
        </Link>
      </div>
    </form>
  );
}
