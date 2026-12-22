import Link from "next/link";

import type { Purchase } from "@/lib/purchases-api";
import { formatDay, formatPrice, formatStamps } from "@/lib/format";

import { PaymentBadge } from "./payment-check";

const headerClass = "px-4 py-3 text-left text-sm font-extrabold text-ink-muted";
const cellClass = "border-t border-line px-4 py-3";

function itemsSummary(purchase: Purchase): string {
  return purchase.items.map((item) => `${item.quantity}× ${item.productName}`).join(", ");
}

export type EmptyPurchases = { title: string; detail: string };

const noPurchasesYet: EmptyPurchases = {
  title: "Nenhuma compra ainda",
  detail: "Registre a primeira compra para os clientes começarem a juntar carimbos.",
};

export function PurchaseTable({
  purchases,
  empty = noPurchasesYet,
}: {
  purchases: Purchase[];
  empty?: EmptyPurchases;
}) {
  if (purchases.length === 0) {
    return (
      <section className="rounded-card border border-line bg-surface p-6">
        <h2 className="font-display text-xl font-bold">{empty.title}</h2>
        <p className="mt-1 text-ink-muted">{empty.detail}</p>
      </section>
    );
  }
  return (
    <div className="overflow-x-auto rounded-card border border-line bg-surface">
      <table className="w-full border-collapse">
        <thead>
          <tr>
            <th scope="col" className={headerClass}>
              Data
            </th>
            <th scope="col" className={headerClass}>
              Cliente
            </th>
            <th scope="col" className={headerClass}>
              Itens
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              Total
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              Carimbos
            </th>
          </tr>
        </thead>
        <tbody>
          {purchases.map((purchase) => {
            const cancelled = purchase.status === "CANCELLED";
            return (
              <tr key={purchase.id} className={cancelled ? "text-ink-muted" : undefined}>
                <th scope="row" className={`${cellClass} text-left font-bold tabular-nums`}>
                  <Link href={`/purchases/${purchase.id}`} className="text-accent hover:text-accent-strong">
                    {formatDay(purchase.purchasedOn)}
                  </Link>
                </th>
                <td className={cellClass}>
                  <span className="block font-bold">{purchase.customer.name}</span>
                  <span className="mt-1 flex flex-wrap gap-1">
                    {cancelled ? (
                      <span className="inline-flex rounded-full border border-line px-3 py-1 text-sm font-bold">
                        Cancelada
                      </span>
                    ) : (
                      <PaymentBadge purchase={purchase} />
                    )}
                  </span>
                </td>
                <td className={cellClass}>{itemsSummary(purchase)}</td>
                <td className={`${cellClass} text-right tabular-nums`}>{formatPrice(purchase.total)}</td>
                <td className={`${cellClass} text-right tabular-nums`}>{formatStamps(purchase.stamps)}</td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
