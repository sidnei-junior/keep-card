import type { SalesSummary } from "@/lib/insights-api";
import { formatValue, hasFewDays, type Unit, weekdayAverages } from "@/lib/sales-panel";

/** Which days of the week sell more, on average. */
export function WeekdayAverages({ summary, unit }: { summary: SalesSummary; unit: Unit }) {
  const averages = weekdayAverages(summary.days, unit);
  const highest = Math.max(...averages.map(({ value }) => value ?? 0), 1);
  return (
    <section aria-labelledby="weekdays-title" className="min-w-0 rounded-card border border-line bg-surface p-4 sm:p-6">
      <h2 id="weekdays-title" className="font-display text-xl font-bold">
        Média por dia da semana
      </h2>
      <p className="text-sm text-ink-muted">
        {hasFewDays(summary)
          ? "Ainda são poucos dias com venda: a média fica mais confiável com o mês cheio."
          : "Só conta os dias com venda."}
      </p>
      <ul className="mt-4 grid grid-cols-[auto_1fr_auto] items-center gap-x-3 gap-y-2.5">
        {averages.map(({ name, value }) => (
          <li key={name} className="contents">
            <span className="text-ink-muted">{name}</span>
            <span
              className="h-4 rounded-r-sm bg-ink-muted"
              style={{ width: `${((value ?? 0) / highest) * 100}%` }}
              aria-hidden="true"
            />
            {value === undefined ? (
              <span className="text-ink-muted">sem venda</span>
            ) : (
              <strong>{formatValue(value, unit)}</strong>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}
