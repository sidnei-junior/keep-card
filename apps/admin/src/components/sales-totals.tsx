import { formatPrice } from "@/lib/format";
import type { SalesSummary } from "@/lib/insights-api";
import { compare, type Comparison, formatUnits, formatValue } from "@/lib/sales-panel";

function Change({ comparison }: { comparison: Comparison | undefined }) {
  if (!comparison) {
    return <>Sem dados do mês anterior</>;
  }
  const { percent, period } = comparison;
  if (percent === 0) {
    return <>Igual a {period}</>;
  }
  return (
    <>
      <strong className={percent > 0 ? "text-success" : "text-alert"}>
        {percent > 0 ? "+" : "−"}
        {Math.abs(percent)}%
      </strong>{" "}
      em relação a {period}
    </>
  );
}

type TotalProps = { label: string; value: string; alert?: boolean; children: React.ReactNode };

export function Total({ label, value, alert = false, children }: TotalProps) {
  return (
    <div className="rounded-card border border-line bg-surface p-6">
      <dt className="text-ink-muted">{label}</dt>
      <dd>
        <span className={`block font-display text-3xl font-bold ${alert ? "text-alert" : ""}`}>{value}</span>
        <span className="text-sm text-ink-muted">{children}</span>
      </dd>
    </div>
  );
}

/** Headline numbers of a month with sales. */
export function SalesTotals({ summary }: { summary: SalesSummary }) {
  const days = summary.days.length;
  return (
    <dl aria-label="Resumo do mês" className="grid gap-4 lg:grid-cols-3">
      <Total label="Faturamento" value={formatPrice(summary.revenue)}>
        <Change comparison={compare(summary, "revenue")} />
      </Total>
      <Total label="Dindins vendidos" value={formatValue(summary.quantity, "quantity")}>
        <Change comparison={compare(summary, "quantity")} />
      </Total>
      <Total label="Média por dia com venda" value={formatUnits(summary.quantity / days)}>
        {formatPrice(summary.revenue / days)} por dia, em {days} {days === 1 ? "dia" : "dias"} com venda
      </Total>
    </dl>
  );
}
