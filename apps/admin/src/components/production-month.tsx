import Link from "next/link";

import { formatPrice } from "@/lib/format";
import { formatMonth, shiftMonth } from "@/lib/months";
import { formatDay } from "@/lib/production";
import type { ProductionMonth as Month } from "@/lib/production-api";
import { formatValue } from "@/lib/sales-panel";

const headerClass = "px-3 py-3 text-left text-sm font-extrabold whitespace-nowrap text-ink-muted sm:px-4";
const cellClass = "border-t border-line px-3 py-3 whitespace-nowrap sm:px-4";
const arrowClass = "flex size-11 items-center justify-center rounded-full text-ink hover:bg-accent-soft";

function href(day: string, month: string): string {
  return `/production?${new URLSearchParams({ day, month })}`;
}

function Arrow({ direction }: { direction: "previous" | "next" }) {
  return (
    <svg viewBox="0 0 24 24" className="size-5 fill-none stroke-current stroke-2" aria-hidden="true">
      <path d={direction === "previous" ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"} strokeLinecap="round" />
    </svg>
  );
}

type ProductionMonthProps = { production: Month; day: string; currentMonth: string };

export function ProductionMonth({ production, day, currentMonth }: ProductionMonthProps) {
  const { month } = production;
  return (
    <section
      aria-labelledby="production-month"
      className="flex flex-col gap-4 rounded-card border border-line bg-surface p-6"
    >
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 id="production-month" className="font-display text-xl font-bold">
          Produção do mês
        </h2>
        <nav aria-label="Mês" className="flex items-center rounded-full border border-line p-1">
          <Link href={href(day, shiftMonth(month, -1))} scroll={false} aria-label="Mês anterior" className={arrowClass}>
            <Arrow direction="previous" />
          </Link>
          <span aria-live="polite" className="min-w-36 text-center font-extrabold">
            {formatMonth(month)}
          </span>
          {month < currentMonth ? (
            <Link href={href(day, shiftMonth(month, 1))} scroll={false} aria-label="Próximo mês" className={arrowClass}>
              <Arrow direction="next" />
            </Link>
          ) : (
            <span className="flex size-11 items-center justify-center opacity-35">
              <Arrow direction="next" />
            </span>
          )}
        </nav>
      </div>
      {production.days.length === 0 ? (
        <p className="text-ink-muted">Nenhuma produção anotada neste mês.</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full border-collapse">
            <thead>
              <tr>
                <th scope="col" className={headerClass}>
                  Dia
                </th>
                <th scope="col" className={`${headerClass} text-right`}>
                  Dindins
                </th>
                <th scope="col" className={`${headerClass} text-right`}>
                  Custo
                </th>
              </tr>
            </thead>
            <tbody>
              {production.days.map((recorded) => (
                <tr key={recorded.day} className={recorded.day === day ? "bg-accent-soft" : undefined}>
                  <th scope="row" className={`${cellClass} text-left font-bold`}>
                    <Link
                      href={href(recorded.day, month)}
                      scroll={false}
                      aria-current={recorded.day === day ? "date" : undefined}
                      className="text-accent hover:text-accent-strong"
                    >
                      {formatDay(recorded.day)}
                    </Link>
                  </th>
                  <td className={`${cellClass} text-right tabular-nums`}>
                    {formatValue(recorded.quantity, "quantity")}
                  </td>
                  <td className={`${cellClass} text-right tabular-nums`}>{formatPrice(recorded.cost)}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <th scope="row" className={`${cellClass} text-left font-extrabold`}>
                  Total
                </th>
                <td className={`${cellClass} text-right font-extrabold tabular-nums`}>
                  {formatValue(production.quantity, "quantity")}
                </td>
                <td className={`${cellClass} text-right font-extrabold tabular-nums`}>
                  {formatPrice(production.cost)}
                </td>
              </tr>
            </tfoot>
          </table>
        </div>
      )}
    </section>
  );
}
