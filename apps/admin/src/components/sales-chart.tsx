"use client";

import { type ReactNode, useState } from "react";

import { formatDay, formatPrice } from "@/lib/format";
import type { SalesDay, SalesSummary } from "@/lib/insights-api";
import type { ProductionInsights, Rewards, Stock } from "@/lib/production-api";
import {
  axisTicks,
  type ChartDay,
  chartDays,
  type ChartSegment,
  type ChartSeries,
  chartSeries,
  dayTotals,
  type Flavour,
  formatDayWithWeekday,
  formatTick,
  formatUnits,
  formatValue,
  type ProductionChartDay,
  productionChartDays,
  rewardsLegend,
  rewardsSegment,
  stockTicks,
  stockValue,
  type Unit,
  withRewards,
} from "@/lib/sales-panel";

type ChartName = "sales" | "production" | "stock";

type Shown = { number: number; chart: ChartName };

const labelEveryDays = 5;
const daysWithAllTotals = 8;

function dayMonth(day: string): string {
  return formatDay(day).slice(0, 5);
}

function dayOf(month: string, number: number): string {
  return `${month}-${String(number).padStart(2, "0")}`;
}

function describeTotals(day: SalesDay): string {
  const { quantity, revenue } = dayTotals(day);
  return `${formatUnits(quantity)} · ${formatPrice(revenue)}`;
}

function describeRewards({ quantity, cost }: Rewards): string {
  return `${formatUnits(quantity)} · custo ${formatPrice(cost)}`;
}

function describeBar(day: ChartDay, label: string): string {
  const sold = day.sales ? describeTotals(day.sales) : "sem vendas";
  const rewards = day.rewards ? ` + ${formatUnits(day.rewards.quantity)} de brinde` : "";
  return `${label}: ${sold}${rewards}`;
}

/** The bar of a day: its sales, with the rewards on top when it counts units. */
function barOf(day: ChartDay, unit: Unit): { segments: ChartSegment[]; total: number } {
  const rewards = rewardsSegment(day, unit);
  return rewards
    ? { segments: [...day.segments, rewards], total: day.total + rewards.value }
    : { segments: day.segments, total: day.total };
}

function describeMade(day: ProductionChartDay): string {
  const made = day.production?.made ?? [];
  const quantity = made.reduce((sum, entry) => sum + entry.quantity, 0);
  const cost = made.reduce((sum, entry) => sum + entry.cost, 0);
  return `${formatUnits(quantity)} · custo ${formatPrice(cost)}`;
}

function describeStock(stock: Stock): string {
  return `${formatUnits(stock.quantity)} · ${formatPrice(stock.value)}`;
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

function Segments({ segments, unit }: { segments: ChartSegment[]; unit: Unit }) {
  return segments.toReversed().map(({ key, name, color, value }) => (
    <div key={key} className="flex items-baseline gap-2">
      <span className={`h-1 w-3.5 shrink-0 self-center rounded-full ${color}`} />
      <strong className={`shrink-0 whitespace-nowrap ${unit === "revenue" ? "min-w-16" : "min-w-8"}`}>
        {formatValue(value, unit)}
      </strong>
      <span className="text-ink-muted">{name}</span>
    </div>
  ));
}

type DayDetailsProps = {
  day: string;
  sales: ChartDay;
  production?: ProductionChartDay;
  withProduction: boolean;
  center: number;
  unit: Unit;
};

function DayDetails({ day, sales, production, withProduction, center, unit }: DayDetailsProps) {
  const left = center <= 50 ? `min(calc(${center}% + 1rem), calc(100% - 16rem))` : `max(0px, calc(${center}% - 17rem))`;
  const stock = production?.production?.stock;
  const headingClass = "mt-2 text-xs font-extrabold tracking-wide text-ink-muted uppercase";
  return (
    <div
      data-testid="day-details"
      aria-hidden="true"
      className="pointer-events-none absolute top-2 z-10 w-64 rounded-xl border border-line bg-surface p-3 text-sm shadow-lg max-sm:top-[calc(100%+1.75rem)]"
      style={{ left }}
    >
      <strong>{formatDayWithWeekday(day)}</strong>
      {withProduction ? (
        <>
          <p className={headingClass}>Vendido{sales.sales ? ` · ${describeTotals(sales.sales)}` : ""}</p>
          {sales.sales ? <Segments segments={sales.segments} unit={unit} /> : <p>Sem vendas</p>}
          {sales.rewards ? <p className={headingClass}>Brindes · {describeRewards(sales.rewards)}</p> : null}
          <p className={headingClass}>Produzido{production?.total ? ` · ${describeMade(production)}` : ""}</p>
          {production?.total ? <Segments segments={production.segments} unit={unit} /> : <p>Sem produção</p>}
          {stock ? (
            <div className={`mt-2 border-t border-line pt-2 font-bold ${stock.quantity < 0 ? "text-alert" : ""}`}>
              Estoque no fim do dia: {describeStock(stock)}
            </div>
          ) : null}
        </>
      ) : (
        <>
          <Segments segments={sales.segments} unit={unit} />
          {sales.sales ? (
            <div className="mt-2 border-t border-line pt-2 font-bold">{describeTotals(sales.sales)}</div>
          ) : null}
        </>
      )}
    </div>
  );
}

type BarProps = {
  segments: ChartSegment[];
  total: number;
  top: number;
  label: string;
  unit: Unit;
  showTotal: boolean;
  onShow: () => void;
};

function Bar({ segments, total, top, label, unit, showTotal, onShow }: BarProps) {
  const parts = segments.map(({ name, value }) => `${name}: ${formatValue(value, unit)}`).join(", ");
  return (
    <button
      type="button"
      onPointerEnter={onShow}
      onFocus={onShow}
      onClick={onShow}
      aria-label={`${label}. ${parts}`}
      className="absolute inset-0 flex items-end justify-center rounded-sm hover:bg-accent-soft/60 focus-visible:bg-accent-soft/60"
    >
      <span className="relative flex w-[70%] max-w-6 flex-col-reverse" style={{ height: `${(total / top) * 100}%` }}>
        {segments.map(({ key, color, value }, index) => (
          <span
            key={key}
            className={`w-full ${color} ${index === segments.length - 1 ? "rounded-t-sm" : "border-t-2 border-surface"}`}
            style={{ height: `${(value / total) * 100}%` }}
          />
        ))}
        {showTotal ? (
          <span className="absolute bottom-full left-1/2 -translate-x-1/2 text-sm font-extrabold whitespace-nowrap">
            {formatValue(total, unit)}
          </span>
        ) : null}
      </span>
    </button>
  );
}

type PlotProps = {
  title?: string;
  height: string;
  ticks: number[];
  unit: Unit;
  days: number;
  shown: number | undefined;
  onHide: () => void;
  column: (number: number) => ReactNode;
  overlay?: ReactNode;
  details: ReactNode;
};

/** One chart of the card: an axis, grid lines and a column per day, highlighted while any chart shows that day. */
function Plot({ title, height, ticks, unit, days, shown, onHide, column, overlay, details }: PlotProps) {
  const low = ticks[0];
  const span = ticks[ticks.length - 1] - low;
  const position = (tick: number) => `${((tick - low) / span) * 100}%`;
  return (
    <div className="mt-6 first-of-type:mt-8">
      {title ? <h3 className="mb-4 font-bold">{title}</h3> : null}
      <div className={`flex ${height} gap-2 text-xs text-ink-muted`}>
        <div className="relative mb-6 w-12 shrink-0" aria-hidden="true">
          {ticks.map((tick) => (
            <span
              key={tick}
              className="absolute right-0 translate-y-1/2 whitespace-nowrap tabular-nums"
              style={{ bottom: position(tick) }}
            >
              {formatTick(tick, unit)}
            </span>
          ))}
        </div>
        <div
          className="relative mb-6 min-w-0 flex-1 text-ink"
          onPointerLeave={onHide}
          onBlur={onHide}
          onKeyDown={(event) => (event.key === "Escape" ? onHide() : undefined)}
        >
          {ticks.map((tick) => (
            <span
              key={tick}
              className={`absolute inset-x-0 border-t ${tick === 0 && low < 0 ? "border-ink" : "border-line"}`}
              style={{ bottom: position(tick) }}
              aria-hidden="true"
            />
          ))}
          <div className="absolute inset-0 flex">
            {Array.from({ length: days }, (_, index) => index + 1).map((number) => (
              <div
                key={number}
                className={`relative h-full min-w-0 flex-1 rounded-sm ${number === shown ? "bg-accent-soft/60" : ""}`}
              >
                {column(number)}
                <span
                  aria-hidden="true"
                  className={`absolute top-full left-1/2 mt-1 -translate-x-1/2 text-xs text-ink-muted ${
                    number === 1 || number % labelEveryDays === 0 ? "" : "hidden lg:inline"
                  }`}
                >
                  {number}
                </span>
              </div>
            ))}
          </div>
          {overlay}
          {details}
        </div>
      </div>
    </div>
  );
}

function StockLine({ points, ticks, days }: { points: [number, number][]; ticks: number[]; days: number }) {
  const low = ticks[0];
  const span = ticks[ticks.length - 1] - low;
  const height = (value: number) => ((value - low) / span) * 100;
  const last = points.at(-1);
  if (!last) {
    return null;
  }
  return (
    <div className="pointer-events-none absolute inset-0" aria-hidden="true">
      <svg
        viewBox={`0 0 ${days} 100`}
        preserveAspectRatio="none"
        className="absolute inset-0 size-full overflow-visible"
      >
        <polyline
          points={points.map(([number, value]) => `${number - 0.5},${100 - height(value)}`).join(" ")}
          fill="none"
          className={last[1] < 0 ? "stroke-alert" : "stroke-ink"}
          strokeWidth={2}
          strokeLinejoin="round"
          vectorEffect="non-scaling-stroke"
        />
      </svg>
      <span
        className="absolute size-2.5 -translate-x-1/2 translate-y-1/2 rounded-full border-2 border-surface bg-ink"
        style={{ left: `${((last[0] - 0.5) / days) * 100}%`, bottom: `${height(last[1])}%` }}
      />
    </div>
  );
}

const cellClass = "border-t border-line px-3 py-2 text-right tabular-nums";
const headerClass = "px-3 py-2 text-sm font-extrabold text-ink-muted";

type DailyTableProps = {
  month: string;
  days: ChartDay[];
  made?: ProductionChartDay[];
  series: ChartSeries[];
  unit: Unit;
};

function DailyTable({ month, days, made, series, unit }: DailyTableProps) {
  const rows = days.filter((day) => day.sales || day.rewards || made?.[day.number - 1]?.total);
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
              {made ? (
                <>
                  <th scope="col" className={`${headerClass} text-right`}>
                    Brindes
                  </th>
                  <th scope="col" className={`${headerClass} text-right`}>
                    Produzido
                  </th>
                  <th scope="col" className={`${headerClass} text-right`}>
                    Estoque
                  </th>
                </>
              ) : null}
            </tr>
          </thead>
          <tbody>
            {rows.map(({ number, segments, total, rewards }) => {
              const production = made?.[number - 1];
              return (
                <tr key={number}>
                  <th scope="row" className={`${cellClass} text-left`}>
                    {dayMonth(dayOf(month, number))}
                  </th>
                  {series.map(({ key }) => (
                    <td key={key} className={cellClass}>
                      {formatValue(segments.find((segment) => segment.key === key)?.value ?? 0, unit)}
                    </td>
                  ))}
                  <td className={`${cellClass} font-extrabold`}>{formatValue(total, unit)}</td>
                  {made ? (
                    <>
                      <td className={cellClass}>
                        {formatValue((unit === "revenue" ? rewards?.cost : rewards?.quantity) ?? 0, unit)}
                      </td>
                      <td className={cellClass}>{formatValue(production?.total ?? 0, unit)}</td>
                      <td className={cellClass}>
                        {production?.production ? formatValue(stockValue(production.production.stock, unit), unit) : ""}
                      </td>
                    </>
                  ) : null}
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </details>
  );
}

type SalesChartProps = { summary: SalesSummary; flavours: Flavour[]; production?: ProductionInsights; unit: Unit };

/**
 * Stacked bars of sales per day and one color per flavour; with production, two more charts share the days and one
 * tooltip: what was made and the stock left at the end of each day.
 */
export function SalesChart({ summary, flavours, production, unit }: SalesChartProps) {
  const [shown, setShown] = useState<Shown | undefined>();
  const hide = () => setShown(undefined);
  const series = chartSeries(flavours);
  const sold = chartDays(summary, series, unit);
  const days = production ? withRewards(sold, production) : sold;
  const bars = days.map((day) => barOf(day, unit));
  const legend = bars.some(({ segments }) => segments.some(({ key }) => key === rewardsLegend.key))
    ? [...series, rewardsLegend]
    : series;
  const highest = Math.max(...bars.map((bar) => bar.total));
  const bestSold = Math.max(...days.map((day) => day.total));
  const ticks = axisTicks(highest, unit);
  const top = ticks[ticks.length - 1];
  const showAllTotals = unit === "quantity" && summary.days.length <= daysWithAllTotals;
  const bestDay = days.find((day) => day.total === bestSold)?.number;

  const made = production ? productionChartDays(production, series, unit) : undefined;
  const madeHighest = Math.max(0, ...(made ?? []).map((day) => day.total));
  const madeTicks = axisTicks(madeHighest, unit);
  const stockPoints: [number, number][] = (made ?? []).flatMap((day) =>
    day.production ? [[day.number, stockValue(day.production.stock, unit)] as [number, number]] : [],
  );
  const stockAxis = stockTicks(
    stockPoints.map(([, value]) => value),
    unit,
  );

  const details = (chart: ChartName) =>
    shown?.chart === chart &&
    (days[shown.number - 1].sales || days[shown.number - 1].rewards || made?.[shown.number - 1]?.production) ? (
      <DayDetails
        day={dayOf(summary.month, shown.number)}
        sales={days[shown.number - 1]}
        production={made?.[shown.number - 1]}
        withProduction={made !== undefined}
        center={((shown.number - 0.5) / days.length) * 100}
        unit={unit}
      />
    ) : null;
  const show = (chart: ChartName, number: number) => () => setShown({ number, chart });

  return (
    <section aria-labelledby="sales-chart-title" className="rounded-card border border-line bg-surface p-4 sm:p-6">
      <h2 id="sales-chart-title" className="font-display text-xl font-bold">
        {made ? "Vendas, produção e estoque por dia" : "Vendas por dia"}
      </h2>
      <p className="text-sm text-ink-muted">
        {made
          ? `${unit === "revenue" ? "Faturamento, custo de produção e estoque a preço de custo" : "Dindins vendidos, produzidos e em estoque"} por dia.`
          : `${unit === "revenue" ? "Faturamento" : "Dindins vendidos"} por sabor.`}{" "}
        Passe o mouse ou toque num dia para ver os detalhes.
      </p>
      <Legend series={legend} />
      <Plot
        title={made ? "Vendas por dia" : undefined}
        height="h-72"
        ticks={ticks}
        unit={unit}
        days={days.length}
        shown={shown?.number}
        onHide={hide}
        column={(number) => {
          const day = days[number - 1];
          const bar = bars[number - 1];
          return bar.total > 0 ? (
            <Bar
              segments={bar.segments}
              total={bar.total}
              top={top}
              label={describeBar(day, formatDayWithWeekday(dayOf(summary.month, number)))}
              unit={unit}
              showTotal={showAllTotals || number === bestDay}
              onShow={show("sales", number)}
            />
          ) : null;
        }}
        details={details("sales")}
      />
      {made ? (
        <>
          <Plot
            title="Produção por dia"
            height="h-48"
            ticks={madeTicks}
            unit={unit}
            days={made.length}
            shown={shown?.number}
            onHide={hide}
            column={(number) => {
              const day = made[number - 1];
              return day.total > 0 ? (
                <Bar
                  segments={day.segments}
                  total={day.total}
                  top={madeTicks[madeTicks.length - 1]}
                  label={`Produção de ${formatDayWithWeekday(dayOf(summary.month, number))}: ${describeMade(day)}`}
                  unit={unit}
                  showTotal={unit === "quantity"}
                  onShow={show("production", number)}
                />
              ) : null;
            }}
            details={details("production")}
          />
          <Plot
            title="Estoque no fim do dia"
            height="h-40"
            ticks={stockAxis}
            unit={unit}
            days={made.length}
            shown={shown?.number}
            onHide={hide}
            column={(number) =>
              made[number - 1].production ? (
                <span
                  aria-hidden="true"
                  data-testid={`stock-${number}`}
                  className="absolute inset-0"
                  onPointerEnter={show("stock", number)}
                />
              ) : null
            }
            overlay={<StockLine points={stockPoints} ticks={stockAxis} days={made.length} />}
            details={details("stock")}
          />
        </>
      ) : null}
      <DailyTable month={summary.month} days={days} made={made} series={series} unit={unit} />
    </section>
  );
}
