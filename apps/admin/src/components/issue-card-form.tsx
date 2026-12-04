"use client";

import Link from "next/link";
import { useActionState, useEffect, useId, useState } from "react";

import { findCustomers, issueCardAction, type IssueCardState } from "@/app/(dashboard)/cards/actions";
import type { CardOwner } from "@/lib/cards-api";
import { formatCardNumber, formatPhone } from "@/lib/format";

const searchDelayMs = 250;
const minQueryLength = 2;

const inputClass = "min-h-11 rounded-xl border border-line bg-surface px-3 font-normal";
const primaryButtonClass =
  "min-h-12 rounded-full bg-accent px-6 font-extrabold text-on-accent hover:bg-accent-strong disabled:opacity-60";
const secondaryButtonClass =
  "inline-flex min-h-12 items-center rounded-full border border-line px-6 font-bold text-ink no-underline hover:bg-surface";

function ownerDetail(owner: CardOwner): string {
  const account = owner.anonymous ? "sem conta" : (owner.email ?? "com conta");
  return owner.phone ? `${account} · ${formatPhone(owner.phone)}` : account;
}

function useCustomerSearch(query: string, enabled: boolean): CardOwner[] {
  const [results, setResults] = useState<{ query: string; customers: CardOwner[] }>({ query: "", customers: [] });
  useEffect(() => {
    if (!enabled || query.trim().length < minQueryLength) {
      return;
    }
    let current = true;
    const timer = setTimeout(async () => {
      const customers = await findCustomers(query);
      if (current) {
        setResults({ query, customers });
      }
    }, searchDelayMs);
    return () => {
      current = false;
      clearTimeout(timer);
    };
  }, [query, enabled]);
  return enabled && results.query === query ? results.customers : [];
}

function IssuedCard({
  issued,
  onIssueAnother,
}: {
  issued: NonNullable<IssueCardState["issued"]>;
  onIssueAnother: () => void;
}) {
  return (
    <section role="status" className="flex max-w-xl flex-col gap-4 rounded-card border border-line bg-surface p-6">
      <p className="font-display text-5xl font-bold tabular-nums">{formatCardNumber(issued.number)}</p>
      <p className="text-lg">
        Card emitido para <strong>{issued.customerName}</strong>.
      </p>
      <div className="flex flex-wrap gap-3">
        <button type="button" onClick={onIssueAnother} className={primaryButtonClass}>
          Emitir outro
        </button>
        <Link href="/cards" className={secondaryButtonClass}>
          Ver cards
        </Link>
      </div>
    </section>
  );
}

function IssueCardFields({ onIssueAnother }: { onIssueAnother: () => void }) {
  const [state, formAction, pending] = useActionState<IssueCardState, FormData>(issueCardAction, {});
  const [query, setQuery] = useState(state.customerName ?? "");
  const [selected, setSelected] = useState<CardOwner | undefined>();
  const customers = useCustomerSearch(query, !selected);
  const inputId = useId();
  const phoneId = useId();
  const resultsId = useId();
  const errorId = useId();

  if (state.issued) {
    return <IssuedCard issued={state.issued} onIssueAnother={onIssueAnother} />;
  }

  return (
    <form action={formAction} noValidate className="flex max-w-xl flex-col gap-5">
      {selected ? (
        <div className="flex flex-col gap-3 rounded-card border border-line bg-surface p-4">
          <input type="hidden" name="customerId" value={selected.id} />
          <p>
            Card para <strong>{selected.name}</strong> <span className="text-ink-muted">({ownerDetail(selected)})</span>
          </p>
          <button
            type="button"
            onClick={() => setSelected(undefined)}
            className="self-start font-bold text-accent underline hover:text-accent-strong"
          >
            Trocar cliente
          </button>
        </div>
      ) : (
        <div className="flex flex-col gap-1.5">
          <label htmlFor={inputId} className="font-bold">
            Nome do cliente
          </label>
          <input
            id={inputId}
            name="customerName"
            autoComplete="off"
            maxLength={120}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            aria-describedby={state.error ? errorId : undefined}
            aria-invalid={state.error ? true : undefined}
            className={inputClass}
          />
          <span className="text-sm text-ink-muted">
            Busque por nome, e-mail ou telefone. Se não encontrar, emita para um cliente novo, sem conta, com esse nome.
          </span>
          {customers.length > 0 ? (
            <ul id={resultsId} aria-label="Clientes encontrados" className="mt-2 flex flex-col gap-2">
              {customers.map((customer) => (
                <li key={customer.id}>
                  <button
                    type="button"
                    onClick={() => setSelected(customer)}
                    className="flex min-h-11 w-full items-center justify-between gap-3 rounded-xl border border-line bg-surface px-3 text-left hover:border-accent"
                  >
                    <span className="font-bold">{customer.name}</span>
                    <span className="text-sm text-ink-muted">{ownerDetail(customer)}</span>
                  </button>
                </li>
              ))}
            </ul>
          ) : null}
          <label htmlFor={phoneId} className="mt-3 font-bold">
            Telefone (opcional)
          </label>
          <input
            id={phoneId}
            name="customerPhone"
            type="tel"
            inputMode="tel"
            autoComplete="off"
            maxLength={20}
            defaultValue={state.customerPhone}
            placeholder="(84) 99818-3984"
            className={inputClass}
          />
          <span className="text-sm text-ink-muted">
            Só para cliente novo. Com DDD; ajuda a encontrar o cliente depois.
          </span>
        </div>
      )}
      {state.error ? (
        <p id={errorId} role="alert" className="font-bold text-alert">
          {state.error}
        </p>
      ) : null}
      <div className="flex flex-wrap gap-3">
        <button type="submit" disabled={pending} className={primaryButtonClass}>
          {pending ? "Emitindo…" : selected ? "Emitir card" : "Emitir para cliente novo"}
        </button>
        <Link href="/cards" className={secondaryButtonClass}>
          Cancelar
        </Link>
      </div>
    </form>
  );
}

export function IssueCardForm() {
  const [attempt, setAttempt] = useState(0);
  return <IssueCardFields key={attempt} onIssueAnother={() => setAttempt((value) => value + 1)} />;
}
