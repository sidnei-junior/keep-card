import { formatPrice } from "./format";
import type { Sale, SalesDay, SalesSummary } from "./insights-api";
import { daysIn, formatMonthName } from "./months";

/** What the panel measures: units sold or money. */
export type Unit = "quantity" | "revenue";

export type Flavour = { productId: string; name: string; color: string };

export type ChartSeries = { key: string; name: string; color: string; productIds: string[] };

export type ChartSegment = { key: string; name: string; color: string; value: number };

export type ChartDay = { number: number; segments: ChartSegment[]; total: number; sales?: SalesDay };

export type WeekdayAverage = { name: string; value: number | undefined };

export type Comparison = { percent: number; period: string };

const flavourColors = ["bg-flavour-1", "bg-flavour-2", "bg-flavour-3", "bg-flavour-4", "bg-flavour-5", "bg-flavour-6"];
const otherColor = "bg-flavour-other";
const ticksWanted = 4;
const reliableDays = 14;
const centsPerReal = 100;
const count = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 1 });
const average = new Intl.NumberFormat("pt-BR", { minimumFractionDigits: 1, maximumFractionDigits: 1 });
const wholeReais = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL", maximumFractionDigits: 0 });
const weekdays = ["seg", "ter", "qua", "qui", "sex", "sáb", "dom"];

export function chooseUnit(requested: string | string[] | undefined): Unit {
  return requested === "revenue" ? "revenue" : "quantity";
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
 * Lists the flavours sold in the month in catalog order. The color follows the product's position in the whole
 * catalog, oldest first, so a flavour looks the same in every month; past the last color they share a neutral one.
 */
export function flavoursOf(summary: SalesSummary, catalog: { id: string; createdAt: string }[]): Flavour[] {
  const positions = new Map(
    catalog.toSorted((a, b) => a.createdAt.localeCompare(b.createdAt)).map((product, index) => [product.id, index]),
  );
  const positionOf = (productId: string) => positions.get(productId) ?? Number.MAX_SAFE_INTEGER;
  return summary.products
    .toSorted((a, b) => positionOf(a.productId) - positionOf(b.productId))
    .map(({ productId, name }) => ({ productId, name, color: flavourColors[positionOf(productId)] ?? otherColor }));
}

/** One series per flavour with its own color, and a last one for the flavours without it. */
export function chartSeries(flavours: Flavour[]): ChartSeries[] {
  const others = flavours.filter((flavour) => flavour.color === otherColor);
  const series = flavours
    .filter((flavour) => flavour.color !== otherColor)
    .map(({ productId, name, color }) => ({ key: productId, name, color, productIds: [productId] }));
  if (others.length === 0) {
    return series;
  }
  const productIds = others.map((flavour) => flavour.productId);
  return [...series, { key: "others", name: "Outros sabores", color: otherColor, productIds }];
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
    const totals = days
      .filter(({ day }) => (new Date(`${day}T00:00:00Z`).getUTCDay() + 6) % weekdays.length === index)
      .map((day) => sumOf(day.sales, unit));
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
