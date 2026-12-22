"use client";

import { useActionState, useId } from "react";

import { type ChangePurchaseState, checkPaymentAction } from "@/app/(dashboard)/purchases/[id]/actions";
import { formatDate } from "@/lib/format";
import type { Purchase } from "@/lib/purchases-api";

import { primaryButtonClass, secondaryButtonClass } from "./customer-search";
import { ErrorToast } from "./error-toast";

export function PaymentCheck({ purchase }: { purchase: Purchase }) {
  const paid = purchase.paymentStatus === "PAID";
  const [state, action, pending] = useActionState<ChangePurchaseState, FormData>(
    checkPaymentAction.bind(null, purchase.id, paid ? "UNCHECKED" : "PAID"),
    {},
  );
  const headingId = useId();
  return (
    <section
      aria-labelledby={headingId}
      className="flex max-w-2xl flex-col gap-3 rounded-card border border-line bg-surface p-4"
    >
      <h2 id={headingId} className="font-display text-xl font-bold">
        Pagamento
      </h2>
      <p className="flex flex-wrap items-center gap-2">
        <PaymentBadge purchase={purchase} />
        <span className="text-ink-muted">
          {paid && purchase.paidAt
            ? `Conferido em ${formatDate(purchase.paidAt)}.`
            : "Marque quando o dinheiro desta compra entrar."}
        </span>
      </p>
      <ErrorToast state={state} />
      <form action={action}>
        <button type="submit" disabled={pending} className={paid ? secondaryButtonClass : primaryButtonClass}>
          {pending ? "Salvando…" : paid ? "Desfazer pagamento" : "Marcar como paga"}
        </button>
      </form>
    </section>
  );
}

export function PaymentBadge({ purchase }: { purchase: Purchase }) {
  return purchase.paymentStatus === "PAID" ? (
    <span className="inline-flex rounded-full border border-success px-3 py-1 text-sm font-bold text-success">
      Paga
    </span>
  ) : (
    <span className="inline-flex rounded-full bg-accent-soft px-3 py-1 text-sm font-bold text-accent-strong">
      Não checada
    </span>
  );
}
