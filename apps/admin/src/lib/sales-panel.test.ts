import { describe, expect, it } from "vitest";

import type { SalesSummary } from "./insights-api";
import type { ProductionInsights } from "./production-api";
import {
  axisTicks,
  chartDays,
  chartSeries,
  chooseProducts,
  chooseUnit,
  compare,
  flavoursOf,
  formatAverage,
  formatDayWithWeekday,
  formatTick,
  formatUnits,
  formatValue,
  hasFewDays,
  panelHref,
  productionChartDays,
  rewardsSegment,
  stockTicks,
  stockValue,
  toggleProduct,
  weekdayAverages,
  withRewards,
} from "./sales-panel";

const summary: SalesSummary = {
  month: "2026-12",
  quantity: 9,
  revenue: 6200,
  products: [
    { productId: "maracuja", name: "Maracujá", quantity: 5, revenue: 4000 },
    { productId: "nutella", name: "Nutella", quantity: 4, revenue: 2200 },
  ],
  days: [
    { day: "2026-12-05", sales: [{ productId: "nutella", quantity: 2, revenue: 1000 }] },
    {
      day: "2026-12-12",
      sales: [
        { productId: "maracuja", quantity: 5, revenue: 4000 },
        { productId: "nutella", quantity: 2, revenue: 1200 },
      ],
    },
  ],
  previous: { from: "2026-11-01", to: "2026-11-13", quantity: 6, revenue: 6200 },
};

const catalog = [
  { id: "maracuja", createdAt: "2026-12-12T16:17:01Z", color: "YELLOW" as const },
  { id: "uva", createdAt: "2026-12-08T13:50:48Z", color: "PURPLE" as const },
  { id: "nutella", createdAt: "2026-11-30T11:29:17Z", color: "BROWN" as const },
];

describe("flavoursOf", () => {
  it("orders flavours by their place in the catalog and paints them with the product color", () => {
    expect(flavoursOf(summary, catalog)).toEqual([
      { productId: "nutella", name: "Nutella", color: "bg-flavour-brown" },
      { productId: "maracuja", name: "Maracujá", color: "bg-flavour-yellow" },
    ]);
  });

  it("keeps one series per flavour even when two share a color", () => {
    const sameColor = catalog.map((product) => ({ ...product, color: "PINK" as const }));

    expect(chartSeries(flavoursOf(summary, sameColor))).toEqual([
      { key: "nutella", name: "Nutella", color: "bg-flavour-pink", productIds: ["nutella"] },
      { key: "maracuja", name: "Maracujá", color: "bg-flavour-pink", productIds: ["maracuja"] },
    ]);
  });

  it("adds flavours made but not sold in the month, named after the catalog", () => {
    const named = catalog.map((product) => ({ ...product, name: product.id.toUpperCase() }));

    expect(
      flavoursOf(summary, named, ["uva", "nutella", "coco"]).map(({ productId, name }) => [productId, name]),
    ).toEqual([
      ["nutella", "Nutella"],
      ["uva", "UVA"],
      ["maracuja", "Maracujá"],
    ]);
  });

  it("gives products missing from the catalog a neutral color, after the known ones", () => {
    expect(flavoursOf(summary, catalog.slice(2))).toEqual([
      { productId: "nutella", name: "Nutella", color: "bg-flavour-brown" },
      { productId: "maracuja", name: "Maracujá", color: "bg-flavour-unknown" },
    ]);
  });
});

describe("chartDays", () => {
  it.each([
    { unit: "quantity" as const, total: 7, values: [2, 5] },
    { unit: "revenue" as const, total: 5200, values: [1200, 4000] },
  ])("stacks each day's $unit in flavour order", ({ unit, total, values }) => {
    const days = chartDays(summary, chartSeries(flavoursOf(summary, catalog)), unit);

    expect(days).toHaveLength(31);
    expect(days[11]).toMatchObject({ number: 12, total });
    expect(days[11].segments.map(({ value }) => value)).toEqual(values);
    expect(days[4].segments.map(({ key }) => key)).toEqual(["nutella"]);
    expect(days[0]).toEqual({ number: 1, segments: [], total: 0 });
  });
});

describe("withRewards", () => {
  const production = {
    month: "2026-12",
    days: [
      { day: "2026-12-01", made: [], rewards: { quantity: 0, cost: 0 }, stock: { quantity: 0, value: 0 } },
      { day: "2026-12-12", made: [], rewards: { quantity: 3, cost: 900 }, stock: { quantity: 0, value: 0 } },
    ],
  } as unknown as ProductionInsights;
  const days = withRewards(chartDays(summary, chartSeries(flavoursOf(summary, catalog)), "quantity"), production);

  it("puts each day's rewards next to its sales and leaves days without them alone", () => {
    expect(days[11]).toMatchObject({ total: 7, rewards: { quantity: 3, cost: 900 } });
    expect(days[0]).toEqual({ number: 1, segments: [], total: 0 });
  });

  it.each([
    { unit: "quantity" as const, segment: { key: "rewards", name: "Brindes", color: "bg-ink", value: 3 } },
    { unit: "revenue" as const, segment: undefined },
  ])("stacks rewards only when counting units: $unit", ({ unit, segment }) => {
    expect(rewardsSegment(days[11], unit)).toEqual(segment);
    expect(rewardsSegment(days[0], unit)).toBeUndefined();
  });
});

describe("productionChartDays", () => {
  const production: ProductionInsights = {
    month: "2026-12",
    quantity: 30,
    cost: 9000,
    batches: 1,
    rewards: { quantity: 0, cost: 0 },
    stock: { quantity: 25, value: 7500 },
    soldCost: 0,
    days: [
      { day: "2026-12-01", made: [], rewards: { quantity: 0, cost: 0 }, stock: { quantity: 0, value: 0 } },
      {
        day: "2026-12-02",
        made: [
          { productId: "maracuja", quantity: 20, cost: 6000 },
          { productId: "nutella", quantity: 10, cost: 3000 },
        ],
        rewards: { quantity: 0, cost: 0 },
        stock: { quantity: 25, value: 7500 },
      },
    ],
  };

  it.each([
    { unit: "quantity" as const, total: 30, values: [10, 20] },
    { unit: "revenue" as const, total: 9000, values: [3000, 6000] },
  ])("stacks what was made each day in $unit", ({ unit, total, values }) => {
    const days = productionChartDays(production, chartSeries(flavoursOf(summary, catalog)), unit);

    expect(days).toHaveLength(31);
    expect(days[1]).toMatchObject({ number: 2, total, production: production.days[1] });
    expect(days[1].segments.map(({ value }) => value)).toEqual(values);
    expect(days[0]).toMatchObject({ number: 1, total: 0, segments: [] });
    expect(days[2]).toEqual({ number: 3, segments: [], total: 0 });
  });
});

describe("stock axis", () => {
  it.each([
    { values: [40, 136], ticks: [0, 50, 100, 150] },
    { values: [-3, 136], ticks: [-50, 0, 50, 100, 150] },
    { values: [-12, -3], ticks: [-15, -10, -5, 0] },
    { values: [], ticks: [0, 1] },
  ])("covers $values", ({ values, ticks }) => {
    expect(stockTicks(values, "quantity")).toEqual(ticks);
  });

  it("reads units or money", () => {
    expect(stockValue({ quantity: 3, value: 900 }, "quantity")).toBe(3);
    expect(stockValue({ quantity: 3, value: 900 }, "revenue")).toBe(900);
  });
});

describe("axisTicks", () => {
  it.each([
    { highest: 26, unit: "quantity" as const, ticks: [0, 10, 20, 30] },
    { highest: 3, unit: "quantity" as const, ticks: [0, 1, 2, 3] },
    { highest: 1, unit: "quantity" as const, ticks: [0, 1] },
    { highest: 0, unit: "quantity" as const, ticks: [0, 1] },
    { highest: 25_900, unit: "revenue" as const, ticks: [0, 10_000, 20_000, 30_000] },
    { highest: 600, unit: "revenue" as const, ticks: [0, 200, 400, 600] },
  ])("goes up to $highest $unit in round steps", ({ highest, unit, ticks }) => {
    expect(axisTicks(highest, unit)).toEqual(ticks);
  });
});

describe("weekdayAverages", () => {
  it("averages the days with sales, Monday first", () => {
    const averages = weekdayAverages(summary.days, "quantity");

    expect(averages.map(({ name }) => name)).toEqual(["seg", "ter", "qua", "qui", "sex", "sáb", "dom"]);
    expect(averages[5].value).toBe(4.5);
    expect(averages[6].value).toBeUndefined();
  });

  it("knows when there is little data", () => {
    const days = Array.from({ length: 14 }, () => summary.days[0]);

    expect(hasFewDays(summary)).toBe(true);
    expect(hasFewDays({ ...summary, days })).toBe(false);
  });
});

describe("compare", () => {
  it.each([
    { unit: "quantity" as const, to: "2026-11-13", percent: 50, period: "1 a 13 de novembro" },
    { unit: "revenue" as const, to: "2026-11-30", percent: 0, period: "novembro" },
  ])("compares $unit with the days up to $to", ({ unit, to, percent, period }) => {
    expect(compare({ ...summary, previous: { ...summary.previous, to } }, unit)).toEqual({ percent, period });
  });

  it("has nothing to say without earlier sales", () => {
    const previous = { ...summary.previous, quantity: 0, revenue: 0 };

    expect(compare({ ...summary, previous }, "quantity")).toBeUndefined();
  });
});

describe("formatting", () => {
  it("reads the unit from the URL", () => {
    expect(chooseUnit("revenue")).toBe("revenue");
    expect(chooseUnit(undefined)).toBe("quantity");
    expect(chooseUnit("anything")).toBe("quantity");
  });

  it("writes units and money", () => {
    expect(formatUnits(1)).toBe("1 dindin");
    expect(formatUnits(11.6)).toBe("11,6 dindins");
    expect(formatAverage(4)).toBe("4,0");
    expect(formatValue(26, "quantity")).toBe("26");
    expect(formatValue(18_300, "revenue")).toBe("R$ 183,00");
    expect(formatTick(20_000, "revenue")).toBe("R$ 200");
    expect(formatTick(20, "quantity")).toBe("20");
  });

  it.each([
    { day: "2026-12-07", label: "07/12 · segunda" },
    { day: "2026-12-11", label: "11/12 · sexta" },
    { day: "2026-12-13", label: "13/12 · domingo" },
  ])("names the weekday of $day", ({ day, label }) => {
    expect(formatDayWithWeekday(day)).toBe(label);
  });
});

describe("product filter", () => {
  it.each([
    [undefined, []],
    ["", []],
    ["uva,nutella", ["uva", "nutella"]],
    ["uva,uva,sumiu", ["uva"]],
    [["uva", "nutella"], []],
  ])("reads %j from the URL", (requested, expected) => {
    expect(chooseProducts(requested, ["uva", "nutella"])).toEqual(expected);
  });

  it.each([
    [[], "uva", ["uva"]],
    [["uva"], "nutella", ["uva", "nutella"]],
    [["uva", "nutella"], "uva", ["nutella"]],
  ])("toggles %j with %s", (chosen, productId, expected) => {
    expect(toggleProduct(chosen, productId)).toEqual(expected);
  });

  it.each([
    [[], "/insights?month=2026-11&unit=quantity"],
    [["uva", "nutella"], "/insights?month=2026-11&unit=quantity&products=uva,nutella"],
  ])("keeps %j in the panel link", (products, expected) => {
    expect(panelHref("2026-11", "quantity", products)).toBe(expected);
  });
});
