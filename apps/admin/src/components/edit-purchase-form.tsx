"use client";

import Link from "next/link";
import { useActionState, useId, useState } from "react";

import {
  cancelPurchaseAction,
  type ChangePurchaseState,
  editPurchaseAction,
} from "@/app/(dashboard)/purchases/[id]/actions";
import type { ProductOption } from "@/lib/purchase-form";
import type { Purchase } from "@/lib/purchases-api";

import { inputClass, ownerDetail, primaryButtonClass, secondaryButtonClass } from "./customer-search";
import { newLine, PurchaseLines, useLines } from "./purchase-lines";

function optionsFor(purchase: Purchase, products: ProductOption[]): ProductOption[] {
  const byId = new Map(products.map((product) => [product.id, product]));
  purchase.items.forEach((item) =>
    byId.set(item.productId, {
      id: item.productId,
      name: item.productName,
      price: item.unitPrice,
      stampValue: item.stampValue,
    }),
  );
  return [...byId.values()];
}

function CancelPurchase({ id }: { id: string }) {
  const [state, cancelAction, pending] = useActionState<ChangePurchaseState, FormData>(
    cancelPurchaseAction.bind(null, id),
    {},
  );
  const [confirming, setConfirming] = useState(false);
  return (
    <section className="flex max-w-2xl flex-col gap-3 rounded-card border border-line bg-surface p-4">
      <h2 className="font-display text-xl font-bold">Cancelar compra</h2>
      <p className="text-ink-muted">A compra continua no histórico como cancelada e os carimbos dela são estornados.</p>
      {state.error ? (
        <p role="alert" className="font-bold text-alert">
          {state.error}
        </p>
      ) : null}
      {confirming ? (
        <form action={cancelAction} className="flex flex-wrap gap-3">
          <button type="submit" disabled={pending} className={primaryButtonClass}>
            {pending ? "Cancelando…" : "Sim, cancelar compra"}
          </button>
          <button type="button" onClick={() => setConfirming(false)} className={secondaryButtonClass}>
            Não cancelar
          </button>
        </form>
      ) : (
        <button type="button" onClick={() => setConfirming(true)} className={`${secondaryButtonClass} self-start`}>
          Cancelar compra
        </button>
      )}
    </section>
  );
}

/**
 * Products already in the purchase keep the values copied when it was registered, even if the catalog changed or
 * the product was deactivated since, so the options and totals use those copies.
 */
export function EditPurchaseForm({
  purchase,
  products,
  today,
}: {
  purchase: Purchase;
  products: ProductOption[];
  today: string;
}) {
  const [state, formAction, pending] = useActionState<ChangePurchaseState, FormData>(
    editPurchaseAction.bind(null, purchase.id),
    {},
  );
  const [lines, setLines] = useLines(purchase.items.map((item) => newLine(item.productId, String(item.quantity))));
  const dateId = useId();
  const errorId = useId();

  return (
    <>
      <form action={formAction} noValidate className="flex max-w-2xl flex-col gap-6">
        <input type="hidden" name="customerId" value={purchase.customer.id} />
        <p>
          Compra de <strong>{purchase.customer.name}</strong>{" "}
          <span className="text-ink-muted">({ownerDetail(purchase.customer)})</span>
        </p>
        <PurchaseLines products={optionsFor(purchase, products)} lines={lines} onChange={setLines} />
        <div className="flex w-48 flex-col gap-1.5">
          <label htmlFor={dateId} className="font-bold">
            Data da compra
          </label>
          <input
            id={dateId}
            name="purchasedOn"
            type="date"
            defaultValue={purchase.purchasedOn}
            max={today}
            className={inputClass}
          />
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
            {pending ? "Salvando…" : "Salvar alterações"}
          </button>
          <Link href="/purchases" className={secondaryButtonClass}>
            Voltar
          </Link>
        </div>
      </form>
      <CancelPurchase id={purchase.id} />
    </>
  );
}
