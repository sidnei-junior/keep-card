"use client";

import { useActionState } from "react";

import { type ProductionFormState, saveProductionAction } from "@/app/(dashboard)/production/actions";
import { formatPrice } from "@/lib/format";
import { colorSwatches } from "@/lib/product-colors";
import { formatDay, type ProductionRow, quantityField } from "@/lib/production";
import { formatUnits } from "@/lib/sales-panel";

import { ErrorToast } from "./error-toast";

const inputClass = "min-h-11 w-24 rounded-xl border border-line bg-surface px-3 text-right tabular-nums";

function Row({ row, value, error }: { row: ProductionRow; value: string; error?: string }) {
  const inputId = quantityField(row.productId);
  const errorId = `${inputId}-error`;
  return (
    <li className="flex flex-wrap items-center gap-x-3 gap-y-1 border-t border-line py-3 first:border-t-0">
      <span className={`size-3 shrink-0 rounded-full ${colorSwatches[row.color]}`} aria-hidden="true" />
      <label htmlFor={inputId} className="min-w-0 flex-1 font-bold">
        {row.name}
        <span className="block text-sm font-normal text-ink-muted">{formatPrice(row.unitCost)} cada</span>
      </label>
      <input type="hidden" name="productId" value={row.productId} />
      <input
        id={inputId}
        name={inputId}
        inputMode="numeric"
        placeholder="0"
        defaultValue={value}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className={inputClass}
      />
      {error ? (
        <span id={errorId} className="w-full text-right text-sm font-bold text-alert">
          {error}
        </span>
      ) : null}
    </li>
  );
}

/** The whole day is saved at once, so clearing a field removes that flavour from the day. */
export function ProductionForm({ day, rows }: { day: string; rows: ProductionRow[] }) {
  const [state, formAction, pending] = useActionState<ProductionFormState, FormData>(saveProductionAction, {});
  const errors = state.errors ?? {};

  if (rows.length === 0) {
    return <p className="text-ink-muted">Cadastre um produto ativo para anotar a produção.</p>;
  }
  return (
    <form action={formAction} noValidate className="flex flex-col gap-4">
      <input type="hidden" name="day" value={day} />
      <ul aria-label={`Produção de ${formatDay(day)}`} className="flex flex-col">
        {rows.map((row) => (
          <Row
            key={row.productId}
            row={row}
            value={state.values?.[row.productId] ?? row.quantity}
            error={errors[row.productId]}
          />
        ))}
      </ul>
      {state.saved ? (
        <p role="status" className="rounded-xl bg-accent-soft px-4 py-3 font-bold">
          Produção de {formatDay(state.saved.day)} salva: {formatUnits(state.saved.quantity)},{" "}
          {formatPrice(state.saved.cost)}.
        </p>
      ) : null}
      <ErrorToast state={state} />
      <div>
        <button
          type="submit"
          disabled={pending}
          className="min-h-12 rounded-full bg-accent px-6 font-extrabold text-on-accent hover:bg-accent-strong disabled:opacity-60"
        >
          {pending ? "Salvando…" : "Salvar produção"}
        </button>
      </div>
    </form>
  );
}
