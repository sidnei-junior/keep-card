import type { Redemption } from "@/lib/redemptions-api";
import { formatDate, formatStamps } from "@/lib/format";

import { CancelRedemptionButton } from "./cancel-redemption-button";

const headerClass = "px-4 py-3 text-left text-sm font-extrabold text-ink-muted";
const cellClass = "border-t border-line px-4 py-3";

export function RedemptionTable({ redemptions }: { redemptions: Redemption[] }) {
  if (redemptions.length === 0) {
    return (
      <section className="rounded-card border border-line bg-surface p-6">
        <h2 className="font-display text-xl font-bold">Nenhum resgate ainda</h2>
        <p className="mt-1 text-ink-muted">Quando um cliente trocar carimbos por um prêmio, o resgate aparece aqui.</p>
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
              Prêmio
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              Carimbos
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              <span className="sr-only">Ações</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {redemptions.map((redemption) => {
            const cancelled = redemption.status === "CANCELLED";
            return (
              <tr key={redemption.id} className={cancelled ? "text-ink-muted" : undefined}>
                <th scope="row" className={`${cellClass} text-left font-bold tabular-nums`}>
                  {formatDate(redemption.createdAt)}
                </th>
                <td className={cellClass}>
                  <span className="block font-bold">{redemption.customer.name}</span>
                  {cancelled ? (
                    <span className="mt-1 inline-flex rounded-full border border-line px-3 py-1 text-sm font-bold">
                      Cancelado
                    </span>
                  ) : null}
                </td>
                <td className={cellClass}>{redemption.productName}</td>
                <td className={`${cellClass} text-right tabular-nums`}>{formatStamps(redemption.cost)}</td>
                <td className={`${cellClass} text-right`}>
                  {cancelled ? null : (
                    <CancelRedemptionButton id={redemption.id} productName={redemption.productName} />
                  )}
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
