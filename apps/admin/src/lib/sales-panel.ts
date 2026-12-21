import { formatDay, formatPrice } from "./format";
import { colorSwatches, type ProductColor, unknownSwatch } from "./product-colors";
import type { Sale, SalesDay, SalesSummary } from "./insights-api";
import { daysIn, formatMonthName } from "./months";
import { queryOf } from "./query";
import type { ProductionInsights, ProductionInsightsDay, Rewards, Stock } from "./production-api";

/** What the panel measures: units sold or money. */
export type Unit = "quantity" | "revenue";

export type Flavour = { productId: string; name: string; color: string };

export type ChartSeries = { key: string; name: string; color: string; productIds: string[] };

export type ChartSegment = { key: string; name: string; color: string; value: number };

export type ChartDay = { number: number; segments: ChartSegment[]; total: number; sales?: SalesDay; rewards?: Rewards };

export type ProductionChartDay = {
  number: number;
  segments: ChartSegment[];
  total: number;
  production?: ProductionInsightsDay;
};

export type WeekdayAverage = { name: string; value: number | undefined };

export type Comparison = { percent: number; period: string };

const ticksWanted = 4;
const reliableDays = 14;
const centsPerReal = 100;
const count = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 1 });
const average = new Intl.NumberFormat("pt-BR", { minimumFractionDigits: 1, maximumFractionDigits: 1 });
const wholeReais = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL", maximumFractionDigits: 0 });
const weekdays = ["seg", "ter", "qua", "qui", "sex", "sáb", "dom"];
const weekdayNames = ["segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo"];

function weekdayIndex(day: string): number {
  return (new Date(`${day}T00:00:00Z`).getUTCDay() + 6) % weekdays.length;
}

export function chooseUnit(requested: string | string[] | undefined): Unit {
  return requested === "revenue" ? "revenue" : "quantity";
}

/** Product ids from `products=a,b`; only ids the catalog knows, so a stale link never breaks the panel. */
export function chooseProducts(requested: string | string[] | undefined, known: string[]): string[] {
  const ids = typeof requested === "string" ? requested.split(",") : [];
  return [...new Set(ids)].filter((id) => known.includes(id));
}

/** Choosing a chosen product again takes it out; an empty choice means every product. */
export function toggleProduct(chosen: string[], productId: string): string[] {
  return chosen.includes(productId) ? chosen.filter((id) => id !== productId) : [...chosen, productId];
}

export function panelHref(month: string, unit: Unit, products: string[]): string {
  return `/insights?${queryOf({ month, unit, products })}`;
}

/** `2026-12-11` reads as `11/12 · sexta`, so a day of the chart says which weekday it fell on. */
export function formatDayWithWeekday(day: string): string {
  return `${formatDay(day).slice(0, 5)} · ${weekdayNames[weekdayIndex(day)]}`;
}

export function formatUnits(quantity: number): string {
  return `${count.format(quantity)} ${quantity === 1 ? "dindin" : "dindins"}`;
}

/** Always one decimal, so the numbers of a column line up. */
export function formatAverage(quantity: number): string {
  return average.format(quantity);
}

export function formatValue(value: number, unit: Unit): string {
  return unit === "revenue" ? formatPrice(value) : count.format(value);
}

export function formatTick(value: number, unit: Unit): string {
  return unit === "revenue" ? wholeReais.format(value / centsPerReal).replace(/\s/u, " ") : count.format(value);
}

/**
 * Lists the flavours sold or made in the month in catalog order, oldest first, so the stacks keep the same order every
 * month. Each flavour wears the color chosen on its product.
 */
export function flavoursOf(
  summary: SalesSummary,
  catalog: { id: string; createdAt: string; color: ProductColor; name?: string }[],
  madeProductIds: string[] = [],
): Flavour[] {
  const ordered = catalog.toSorted((a, b) => a.createdAt.localeCompare(b.createdAt));
  const positions = new Map(ordered.map((product, index) => [product.id, index]));
  const colors = new Map(ordered.map((product) => [product.id, colorSwatches[product.color]]));
  const positionOf = (productId: string) => positions.get(productId) ?? Number.MAX_SAFE_INTEGER;
  const sold = new Set(summary.products.map(({ productId }) => productId));
  const madeOnly = catalog
    .filter(({ id, name }) => madeProductIds.includes(id) && !sold.has(id) && name !== undefined)
    .map(({ id, name = "" }) => ({ productId: id, name }));
  return [...summary.products, ...madeOnly]
    .toSorted((a, b) => positionOf(a.productId) - positionOf(b.productId))
    .map(({ productId, name }) => ({ productId, name, color: colors.get(productId) ?? unknownSwatch }));
}

export function chartSeries(flavours: Flavour[]): ChartSeries[] {
  return flavours.map(({ productId, name, color }) => ({ key: productId, name, color, productIds: [productId] }));
}

function sumOf(sales: Sale[], unit: Unit): number {
  return sales.reduce((sum, sale) => sum + sale[unit], 0);
}

export function dayTotals(day: SalesDay): { quantity: number; revenue: number } {
  return { quantity: sumOf(day.sales, "quantity"), revenue: sumOf(day.sales, "revenue") };
}

/** Every day of the month, the ones without sales included, so the gaps show. */
export function chartDays(summary: SalesSummary, series: ChartSeries[], unit: Unit): ChartDay[] {
  const salesByNumber = new Map(summary.days.map((day) => [Number(day.day.slice(-2)), day]));
  return Array.from({ length: daysIn(summary.month) }, (_, index) => {
    const number = index + 1;
    const sales = salesByNumber.get(number);
    if (!sales) {
      return { number, segments: [], total: 0 };
    }
    const segments = series
      .map(({ key, name, color, productIds }) => ({
        key,
        name,
        color,
        value: sumOf(
          sales.sales.filter((sale) => productIds.includes(sale.productId)),
          unit,
        ),
      }))
      .filter((segment) => segment.value > 0);
    return { number, segments, total: sumOf(sales.sales, unit), sales };
  });
}

/** The rewards handed out on each day, next to its sales; days without rewards stay as they were. */
export function withRewards(days: ChartDay[], production: ProductionInsights): ChartDay[] {
  const byNumber = new Map(production.days.map((day) => [Number(day.day.slice(-2)), day.rewards]));
  return days.map((day) => {
    const rewards = byNumber.get(day.number);
    return rewards && rewards.quantity > 0 ? { ...day, rewards } : day;
  });
}

export const rewardsLegend: ChartSeries = { key: "rewards", name: "Brindes", color: "bg-ink", productIds: [] };

/**
 * Rewards stack over the sales in units only: they bring no revenue, so a bar of money leaves them out and the tooltip
 * gives their cost instead.
 */
export function rewardsSegment(day: ChartDay, unit: Unit): ChartSegment | undefined {
  if (unit !== "quantity" || !day.rewards) {
    return undefined;
  }
  const { key, name, color } = rewardsLegend;
  return { key, name, color, value: day.rewards.quantity };
}

/** Every day of the month, so production lines up with the sales above it; money means what the units cost. */
export function productionChartDays(
  production: ProductionInsights,
  series: ChartSeries[],
  unit: Unit,
): ProductionChartDay[] {
  const byNumber = new Map(production.days.map((day) => [Number(day.day.slice(-2)), day]));
  const valueOf = (made: { quantity: number; cost: number }) => (unit === "revenue" ? made.cost : made.quantity);
  return Array.from({ length: daysIn(production.month) }, (_, index) => {
    const number = index + 1;
    const day = byNumber.get(number);
    if (!day) {
      return { number, segments: [], total: 0 };
    }
    const segments = series
      .map(({ key, name, color, productIds }) => ({
        key,
        name,
        color,
        value: day.made
          .filter((made) => productIds.includes(made.productId))
          .reduce((sum, made) => sum + valueOf(made), 0),
      }))
      .filter((segment) => segment.value > 0);
    return { number, segments, total: day.made.reduce((sum, made) => sum + valueOf(made), 0), production: day };
  });
}

export function stockValue(stock: Stock, unit: Unit): number {
  return unit === "revenue" ? stock.value : stock.quantity;
}

/** Round axis values covering the stock, below zero too when production is missing. */
export function stockTicks(values: number[], unit: Unit): number[] {
  const low = Math.min(0, ...values);
  const high = Math.max(0, ...values);
  const step = axisTicks(high - low, unit)[1];
  const first = Math.floor(low / step);
  const last = Math.max(Math.ceil(high / step), first + 1);
  return Array.from({ length: last - first + 1 }, (_, index) => (first + index) * step);
}

/** Round axis values from zero to the first one at or above the highest bar. */
export function axisTicks(highest: number, unit: Unit): number[] {
  const smallest = unit === "revenue" ? centsPerReal : 1;
  const rough = Math.max(highest / ticksWanted, smallest);
  const magnitude = 10 ** Math.floor(Math.log10(rough));
  const step = [1, 2, 5, 10].map((factor) => factor * magnitude).find((candidate) => candidate >= rough) ?? rough;
  return Array.from({ length: Math.max(Math.ceil(highest / step), 1) + 1 }, (_, index) => index * step);
}

/** Averages of each weekday over its days with sales, Monday first; a weekday without sales has no value. */
export function weekdayAverages(days: SalesDay[], unit: Unit): WeekdayAverage[] {
  return weekdays.map((name, index) => {
    const totals = days.filter(({ day }) => weekdayIndex(day) === index).map((day) => sumOf(day.sales, unit));
    return {
      name,
      value: totals.length > 0 ? totals.reduce((sum, total) => sum + total, 0) / totals.length : undefined,
    };
  });
}

export function hasFewDays(summary: SalesSummary): boolean {
  return summary.days.length < reliableDays;
}

/** Change against the previous period, or nothing when that period has no sales to compare with. */
export function compare(summary: SalesSummary, unit: Unit): Comparison | undefined {
  const { from, to } = summary.previous;
  const before = summary.previous[unit];
  if (before === 0) {
    return undefined;
  }
  const month = from.slice(0, 7);
  const lastDay = Number(to.slice(-2));
  const name = formatMonthName(month);
  return {
    percent: Math.round(((summary[unit] - before) / before) * 100),
    period: lastDay === daysIn(month) ? name : `1 a ${lastDay} de ${name}`,
  };
}
