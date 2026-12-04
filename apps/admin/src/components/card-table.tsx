import Link from "next/link";

import type { Card } from "@/lib/cards-api";
import { formatCardNumber, formatCardStamps, formatDate, formatPhone, formatStamps } from "@/lib/format";

const headerClass = "px-4 py-3 text-left text-sm font-extrabold text-ink-muted";
const cellClass = "border-t border-line px-4 py-3";

export function CardTable({ cards }: { cards: Card[] }) {
  if (cards.length === 0) {
    return (
      <section className="rounded-card border border-line bg-surface p-6">
        <h2 className="font-display text-xl font-bold">Nenhum card ainda</h2>
        <p className="mt-1 text-ink-muted">Emita o primeiro card para começar a lançar compras.</p>
      </section>
    );
  }
  return (
    <div className="overflow-x-auto rounded-card border border-line bg-surface">
      <table className="w-full border-collapse">
        <thead>
          <tr>
            <th scope="col" className={headerClass}>
              Número
            </th>
            <th scope="col" className={headerClass}>
              Cliente
            </th>
            <th scope="col" className={headerClass}>
              Conta
            </th>
            <th scope="col" className={headerClass}>
              Carimbos
            </th>
            <th scope="col" className={headerClass}>
              Emitido em
            </th>
          </tr>
        </thead>
        <tbody>
          {cards.map((card) => (
            <tr key={card.id}>
              <th scope="row" className={`${cellClass} text-left font-display font-bold tabular-nums`}>
                {formatCardNumber(card.number)}
              </th>
              <td className={cellClass}>
                <span className="block font-bold">{card.customer.name}</span>
                {card.customer.phone ? (
                  <span className="block text-sm text-ink-muted">{formatPhone(card.customer.phone)}</span>
                ) : null}
              </td>
              <td className={cellClass}>
                {card.customer.anonymous ? (
                  <span className="flex flex-wrap items-center gap-3">
                    <span className="inline-flex rounded-full border border-line px-3 py-1 text-sm font-bold text-ink-muted">
                      Sem conta
                    </span>
                    <Link
                      href={`/cards/${card.id}/link`}
                      className="text-sm font-bold text-accent hover:text-accent-strong"
                    >
                      Vincular conta
                    </Link>
                  </span>
                ) : (
                  <span className="text-ink-muted">{card.customer.email}</span>
                )}
              </td>
              <td className={`${cellClass} tabular-nums`}>
                {formatCardStamps(card.stamps, card.stampCapacity)}
                {card.redeemed > 0 ? (
                  <span className="block text-sm text-ink-muted">{formatStamps(card.redeemed)} resgatados</span>
                ) : null}
              </td>
              <td className={`${cellClass} tabular-nums`}>{formatDate(card.issuedAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
