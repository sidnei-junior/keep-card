"use client";

import { useState } from "react";

import { formatDay, formatPrice } from "@/lib/format";
import type { SalesDay, SalesSummary } from "@/lib/insights-api";
import {
  axisTicks,
  type ChartDay,
  chartDays,
  type ChartSeries,
  chartSeries,
  dayTotals,
  type Flavour,
  formatDayWithWeekday,
  formatTick,
  formatUnits,
  formatValue,
  type Unit,
} from "@/lib/sales-panel";

const labelEveryDays = 5;
const daysWithAllTotals = 8;

function dayMonth(day: string): string {
  return formatDay(day).slice(0, 5);
}

function describeTotals(day: SalesDay): string {
  const { quantity, revenue } = dayTotals(day);
  return `${formatUnits(quantity)} · ${formatPrice(revenue)}`;
}

function Legend({ series }: { series: ChartSeries[] }) {
  return (
    <ul aria-label="Sabores" className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-sm font-semibold">
      {series.map(({ key, name, color }) => (
        <li key={key} className="flex items-center gap-2">
          <span className={`size-3 rounded-sm ${color}`} aria-hidden="true" />
          {name}
        </li>
      ))}
    </ul>
  );
}

function DayDetails({ day, sales, center, unit }: { day: ChartDay; sales: SalesDay; center: number; unit: Unit }) {
  const left = center <= 50 ? `min(calc(${center}% + 1rem), calc(100% - 16rem))` : `max(0px, calc(${center}% - 17rem))`;
  return (
    <div
      data-testid="day-details"
      aria-hidden="true"
      className="pointer-events-none absolute top-2 z-10 w-64 rounded-xl border border-line bg-surface p-3 text-sm shadow-lg max-sm:top-[calc(100%+1.75rem)]"
      style={{ left }}
    >
      <strong>{formatDayWithWeekday(sales.day)}</strong>
      {day.segments.toReversed().map(({ key, name, color, value }) => (
        <div key={key} className="flex items-baseline gap-2">
          <span className={`h-1 w-3.5 shrink-0 self-center rounded-full ${color}`} />
          <strong className={`shrink-0 whitespace-nowrap ${unit === "revenue" ? "min-w-16" : "min-w-8"}`}>
            {formatValue(value, unit)}
          </strong>
          <span className="text-ink-muted">{name}</span>
        </div>
      ))}
      <div className="mt-2 border-t border-line pt-2 font-bold">{describeTotals(sales)}</div>
    </div>
  );
}

type BarProps = { day: ChartDay; sales: SalesDay; top: number; unit: Unit; showTotal: boolean; onShow: () => void };

function Bar({ day, sales, top, unit, showTotal, onShow }: BarProps) {
  const segments = day.segments.map(({ name, value }) => `${name}: ${formatValue(value, unit)}`).join(", ");
  return (
    <button
      type="button"
      onPointerEnter={onShow}
      onFocus={onShow}
      onClick={onShow}
      aria-label={`${formatDayWithWeekday(sales.day)}: ${describeTotals(sales)}. ${segments}`}
      className="absolute inset-0 flex items-end justify-center rounded-sm hover:bg-accent-soft/60 focus-visible:bg-accent-soft/60"
    >
      <span
        className="relative flex w-[70%] max-w-6 flex-col-reverse"
        style={{ height: `${(day.total / top) * 100}%` }}
      >
        {day.segments.map(({ key, color, value }, index) => (
          <span
            key={key}
            className={`w-full ${color} ${
              index === day.segments.length - 1 ? "rounded-t-sm" : "border-t-2 border-surface"
            }`}
            style={{ height: `${(value / day.total) * 100}%` }}
          />
        ))}
        {showTotal ? (
          <span className="absolute bottom-full left-1/2 -translate-x-1/2 text-sm font-extrabold whitespace-nowrap">
            {formatValue(day.total, unit)}
          </span>
        ) : null}
      </span>
    </button>
  );
}

const cellClass = "border-t border-line px-3 py-2 text-right tabular-nums";
const headerClass = "px-3 py-2 text-sm font-extrabold text-ink-muted";

function SalesTable({ days, series, unit }: { days: ChartDay[]; series: ChartSeries[]; unit: Unit }) {
  return (
    <details className="mt-4">
      <summary className="flex min-h-11 cursor-pointer items-center font-bold text-accent hover:text-accent-strong">
        Ver como tabela
      </summary>
      <div className="overflow-x-auto">
        <table className="w-full border-collapse">
          <thead>
            <tr>
              <th scope="col" className={`${headerClass} text-left`}>
                Dia
              </th>
              {series.map(({ key, name }) => (
                <th key={key} scope="col" className={`${headerClass} text-right`}>
                  {name}
                </th>
              ))}
              <th scope="col" className={`${headerClass} text-right`}>
                Total
              </th>
            </tr>
          </thead>
          <tbody>
            {days.map(({ number, segments, total, sales }) =>
              sales ? (
                <tr key={number}>
                  <th scope="row" className={`${cellClass} text-left`}>
                    {dayMonth(sales.day)}
                  </th>
                  {series.map(({ key }) => (
                    <td key={key} className={cellClass}>
                      {formatValue(segments.find((segment) => segment.key === key)?.value ?? 0, unit)}
                    </td>
                  ))}
                  <td className={`${cellClass} font-extrabold`}>{formatValue(total, unit)}</td>
                </tr>
              ) : null,
            )}
          </tbody>
        </table>
      </div>
    </details>
  );
}

/** Stacked bars, one per day and one color per flavour; the details of a day open on hover, touch or focus. */
export function SalesChart({ summary, flavours, unit }: { summary: SalesSummary; flavours: Flavour[]; unit: Unit }) {
  const [shown, setShown] = useState<number | undefined>();
  const series = chartSeries(flavours);
  const days = chartDays(summary, series, unit);
  const highest = Math.max(...days.map((day) => day.total));
  const ticks = axisTicks(highest, unit);
  const top = ticks[ticks.length - 1];
  const showAllTotals = unit === "quantity" && summary.days.length <= daysWithAllTotals;
  const bestDay = days.find((day) => day.total === highest)?.number;
  const shownDay = days.find((day) => day.number === shown);

  return (
    <section aria-labelledby="sales-chart-title" className="rounded-card border border-line bg-surface p-4 sm:p-6">
      <h2 id="sales-chart-title" className="font-display text-xl font-bold">
        Vendas por dia
      </h2>
      <p className="text-sm text-ink-muted">
        {unit === "revenue" ? "Faturamento" : "Dindins vendidos"} por sabor. Passe o mouse ou toque num dia para ver os
        detalhes.
      </p>
      <Legend series={series} />
      <div className="mt-8 flex h-72 gap-2 text-xs text-ink-muted">
        <div className="relative mb-6 w-12 shrink-0" aria-hidden="true">
          {ticks.map((tick) => (
            <span
              key={tick}
              className="absolute right-0 translate-y-1/2 whitespace-nowrap tabular-nums"
              style={{ bottom: `${(tick / top) * 100}%` }}
            >
              {formatTick(tick, unit)}
            </span>
          ))}
        </div>
        <div
          className="relative mb-6 min-w-0 flex-1 text-ink"
          onPointerLeave={() => setShown(undefined)}
          onBlur={() => setShown(undefined)}
          onKeyDown={(event) => (event.key === "Escape" ? setShown(undefined) : undefined)}
        >
          {ticks.map((tick) => (
            <span
              key={tick}
              className="absolute inset-x-0 border-t border-line"
              style={{ bottom: `${(tick / top) * 100}%` }}
              aria-hidden="true"
            />
          ))}
          <div className="absolute inset-0 flex">
            {days.map((day) => (
              <div key={day.number} className="relative h-full min-w-0 flex-1">
                {day.sales && day.total > 0 ? (
                  <Bar
                    day={day}
                    sales={day.sales}
                    top={top}
                    unit={unit}
                    showTotal={showAllTotals || day.number === bestDay}
                    onShow={() => setShown(day.number)}
                  />
                ) : null}
                <span
                  aria-hidden="true"
                  className={`absolute top-full left-1/2 mt-1 -translate-x-1/2 text-xs text-ink-muted ${
                    day.number === 1 || day.number % labelEveryDays === 0 ? "" : "hidden lg:inline"
                  }`}
                >
                  {day.number}
                </span>
              </div>
            ))}
          </div>
          {shownDay?.sales ? (
            <DayDetails
              day={shownDay}
              sales={shownDay.sales}
              center={((shownDay.number - 0.5) / days.length) * 100}
              unit={unit}
            />
          ) : null}
        </div>
      </div>
      <SalesTable days={days} series={series} unit={unit} />
    </section>
  );
}
