import { formatPrice } from "@/lib/format";
import type { SalesSummary } from "@/lib/insights-api";
import type { ProductionInsights } from "@/lib/production-api";
import { formatUnits, formatValue } from "@/lib/sales-panel";

import { Total } from "./sales-totals";

type ProductionTotalsProps = { summary: SalesSummary; production: ProductionInsights; running: boolean };

/**
 * Headline numbers of a month's production, under the sales ones. A negative stock means production is missing. A
 * reward is never free: the store pays what it cost to make, so it lowers the gross profit without counting as a sale.
 */
export function ProductionTotals({ summary, production, running }: ProductionTotalsProps) {
  const { quantity, cost, batches, stock, soldCost, rewards } = production;
  const missing = stock.quantity < 0;
  return (
    <dl aria-label="Resumo da produção" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <Total label="Dindins produzidos" value={formatValue(quantity, "quantity")}>
        {batches === 0
          ? "Nenhuma produção anotada no mês"
          : `custo de ${formatPrice(cost)} em ${batches} ${batches === 1 ? "lote" : "lotes"}`}
      </Total>
      <Total
        label={running ? "Estoque agora" : "Estoque no fim do mês"}
        value={formatUnits(stock.quantity)}
        alert={missing}
      >
        {missing
          ? "Confira as anotações de produção: está faltando alguma"
          : `${formatPrice(stock.value)} parados, a preço de custo`}
      </Total>
      <Total label="Brindes" value={formatUnits(rewards.quantity)}>
        {rewards.quantity === 0 ? "Nenhum brinde resgatado no mês" : `${formatPrice(rewards.cost)} a preço de custo`}
      </Total>
      <Total label="Lucro bruto" value={formatPrice(summary.revenue - soldCost - rewards.cost)}>
        faturamento − {formatPrice(soldCost)} de custo do vendido − {formatPrice(rewards.cost)} de brindes
      </Total>
    </dl>
  );
}
