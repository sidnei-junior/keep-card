"use client";

import Link from "next/link";
import { useActionState, useId, useState } from "react";

import { registerPurchaseAction, type RegisterPurchaseState } from "@/app/(dashboard)/purchases/actions";
import type { CardOwner } from "@/lib/cards-api";
import { formatCardNumber, formatCardStamps, formatStamps } from "@/lib/format";
import type { ProductOption } from "@/lib/purchase-form";

import {
  inputClass,
  ownerDetail,
  primaryButtonClass,
  secondaryButtonClass,
  useCustomerSearch,
} from "./customer-search";
import { PurchaseLines, useLines } from "./purchase-lines";

function Registered({
  registered,
  onRegisterAnother,
}: {
  registered: NonNullable<RegisterPurchaseState["registered"]>;
  onRegisterAnother: () => void;
}) {
  return (
    <section role="status" className="flex max-w-xl flex-col gap-4 rounded-card border border-line bg-surface p-6">
      <p className="text-lg">
        Compra registrada para <strong>{registered.customerName}</strong>:{" "}
        <strong className="tabular-nums">+{formatStamps(registered.stamps)}</strong> carimbos.
      </p>
      <ul aria-label="Cards do cliente" className="flex flex-col gap-1">
        {registered.cards.map((card) => (
          <li key={card.id} className="tabular-nums">
            <span className="font-display font-bold">{formatCardNumber(card.number)}</span> ·{" "}
            {formatCardStamps(card.stamps, card.stampCapacity)}
            {card.stamps >= card.stampCapacity * 100 ? " · cheio" : ""}
          </li>
        ))}
      </ul>
      <div className="flex flex-wrap gap-3">
        <button type="button" onClick={onRegisterAnother} className={primaryButtonClass}>
          Registrar outra
        </button>
        <Link href="/purchases" className={secondaryButtonClass}>
          Ver compras
        </Link>
      </div>
    </section>
  );
}

function NewCustomerFields({ initialName, onSearchInstead }: { initialName: string; onSearchInstead: () => void }) {
  const nameId = useId();
  const phoneId = useId();
  return (
    <div className="flex flex-col gap-3 rounded-card border border-line bg-surface p-4">
      <p className="font-bold">Cliente novo, sem conta. O primeiro card dele abre junto com a compra.</p>
      <div className="flex flex-col gap-1.5">
        <label htmlFor={nameId} className="font-bold">
          Nome do cliente novo
        </label>
        <input
          id={nameId}
          name="newCustomerName"
          autoComplete="off"
          maxLength={120}
          defaultValue={/\p{L}/u.test(initialName) ? initialName : ""}
          className={inputClass}
        />
      </div>
      <div className="flex flex-col gap-1.5">
        <label htmlFor={phoneId} className="font-bold">
          Telefone (opcional)
        </label>
        <input
          id={phoneId}
          name="newCustomerPhone"
          type="tel"
          inputMode="tel"
          autoComplete="off"
          maxLength={20}
          placeholder="(84) 99818-3984"
          className={inputClass}
        />
      </div>
      <button
        type="button"
        onClick={onSearchInstead}
        className="self-start font-bold text-accent underline hover:text-accent-strong"
      >
        Buscar cliente existente
      </button>
    </div>
  );
}

function RegisterPurchaseFields({
  products,
  today,
  onRegisterAnother,
}: {
  products: ProductOption[];
  today: string;
  onRegisterAnother: () => void;
}) {
  const [state, formAction, pending] = useActionState<RegisterPurchaseState, FormData>(registerPurchaseAction, {});
  const [query, setQuery] = useState("");
  const [selected, setSelected] = useState<CardOwner | undefined>();
  const [newCustomer, setNewCustomer] = useState(false);
  const [lines, setLines] = useLines();
  const customers = useCustomerSearch(query, !selected && !newCustomer);
  const searchId = useId();
  const dateId = useId();
  const errorId = useId();

  if (state.registered) {
    return <Registered registered={state.registered} onRegisterAnother={onRegisterAnother} />;
  }

  return (
    <form action={formAction} noValidate className="flex max-w-2xl flex-col gap-6">
      {selected ? (
        <div className="flex flex-col gap-3 rounded-card border border-line bg-surface p-4">
          <input type="hidden" name="customerId" value={selected.id} />
          <p>
            Compra de <strong>{selected.name}</strong> <span className="text-ink-muted">({ownerDetail(selected)})</span>
          </p>
          <button
            type="button"
            onClick={() => setSelected(undefined)}
            className="self-start font-bold text-accent underline hover:text-accent-strong"
          >
            Trocar cliente
          </button>
        </div>
      ) : newCustomer ? (
        <NewCustomerFields initialName={query} onSearchInstead={() => setNewCustomer(false)} />
      ) : (
        <div className="flex flex-col gap-1.5">
          <label htmlFor={searchId} className="font-bold">
            Cliente
          </label>
          <input
            id={searchId}
            autoComplete="off"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            className={inputClass}
          />
          <span className="text-sm text-ink-muted">Busque por nome, e-mail, telefone ou número do card.</span>
          {customers.length > 0 ? (
            <ul aria-label="Clientes encontrados" className="mt-2 flex flex-col gap-2">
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
          <button
            type="button"
            onClick={() => setNewCustomer(true)}
            className="mt-1 self-start font-bold text-accent underline hover:text-accent-strong"
          >
            Cliente novo
          </button>
        </div>
      )}
      <PurchaseLines products={products} lines={lines} onChange={setLines} />
      <div className="flex w-48 flex-col gap-1.5">
        <label htmlFor={dateId} className="font-bold">
          Data da compra
        </label>
        <input id={dateId} name="purchasedOn" type="date" defaultValue={today} max={today} className={inputClass} />
      </div>
      {state.error ? (
        <p id={errorId} role="alert" className="font-bold text-alert">
          {state.error}
        </p>
      ) : null}
      <div className="flex flex-wrap gap-3">
        <button
          type="submit"
          disabled={pending}
          aria-describedby={state.error ? errorId : undefined}
          className={primaryButtonClass}
        >
          {pending ? "Registrando…" : "Registrar compra"}
        </button>
        <Link href="/purchases" className={secondaryButtonClass}>
          Cancelar
        </Link>
      </div>
    </form>
  );
}

export function RegisterPurchaseForm({ products, today }: { products: ProductOption[]; today: string }) {
  const [attempt, setAttempt] = useState(0);
  return (
    <RegisterPurchaseFields
      key={attempt}
      products={products}
      today={today}
      onRegisterAnother={() => setAttempt((value) => value + 1)}
    />
  );
}
