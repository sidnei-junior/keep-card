import { formatPrice } from "@/lib/format";
import type { SalesSummary } from "@/lib/insights-api";
import { type Flavour, formatAverage, formatValue, type Unit } from "@/lib/sales-panel";

const headerClass = "px-1.5 py-2 text-sm font-extrabold text-ink-muted";
const cellClass = "border-t border-line px-1.5 py-3 text-right tabular-nums";

/** The month's flavours, best sellers first in the chosen unit; a filter dims the flavours left out. */
export function FlavourRanking({
  summary,
  flavours,
  chosen = [],
  unit,
}: {
  summary: SalesSummary;
  flavours: Flavour[];
  chosen?: string[];
  unit: Unit;
}) {
  const leftOut = (productId: string) => chosen.length > 0 && !chosen.includes(productId);
  const colors = new Map(flavours.map(({ productId, color }) => [productId, color]));
  const ranking = summary.products.toSorted((a, b) => b[unit] - a[unit]);
  const strong = (column: Unit) => (column === unit ? "font-extrabold" : "");
  return (
    <section aria-labelledby="ranking-title" className="min-w-0 rounded-card border border-line bg-surface p-4 sm:p-6">
      <h2 id="ranking-title" className="font-display text-xl font-bold">
        Sabores do mês
      </h2>
      <div className="mt-3 overflow-x-auto">
        <table className="w-full border-collapse max-sm:text-sm" aria-labelledby="ranking-title">
          <thead>
            <tr>
              <th scope="col" className={`${headerClass} text-left`}>
                Sabor
              </th>
              <th scope="col" className={`${headerClass} text-right`}>
                Qtd.
              </th>
              <th scope="col" className={`${headerClass} text-right`}>
                Média/dia
              </th>
              <th scope="col" className={`${headerClass} text-right`}>
                Faturamento
              </th>
            </tr>
          </thead>
          <tbody>
            {ranking.map(({ productId, name, quantity, revenue }, index) => (
              <tr key={productId} className={leftOut(productId) ? "text-ink-muted" : ""}>
                <th scope="row" className="border-t border-line px-1.5 py-3 text-left font-semibold">
                  <span className="flex items-baseline gap-2">
                    <span className={`size-3 shrink-0 rounded-sm ${colors.get(productId)}`} aria-hidden="true" />
                    <span>
                      {index + 1}. {name}
                      {chosen.includes(productId) ? <span className="sr-only">, no filtro</span> : null}
                    </span>
                  </span>
                </th>
                <td className={`${cellClass} ${strong("quantity")}`}>{formatValue(quantity, "quantity")}</td>
                <td className={cellClass}>{formatAverage(quantity / summary.days.length)}</td>
                <td className={`${cellClass} whitespace-nowrap ${strong("revenue")}`}>{formatPrice(revenue)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
