import { describe, expect, it } from "vitest";

import { chooseDay, formatDay, productionRows, quantityField, readQuantities } from "./production";

const today = "2026-12-15";

describe("chooseDay", () => {
  it.each([
    { requested: "2026-12-01", day: "2026-12-01" },
    { requested: today, day: today },
    { requested: "2026-12-16", day: today },
    { requested: "2026-02-30", day: today },
    { requested: "ontem", day: today },
    { requested: ["2026-12-01"], day: today },
    { requested: undefined, day: today },
  ])("opens $day when the URL asks for $requested", ({ requested, day }) => {
    expect(chooseDay(requested, today)).toBe(day);
  });
});

it("formats a day with its weekday", () => {
  expect(formatDay("2026-12-15")).toBe("ter., 15/12");
});

describe("productionRows", () => {
  const product = { active: true, productionCost: 300 };
  const products = [
    { ...product, id: "m", name: "Maracujá", color: "YELLOW" as const, createdAt: "2026-12-12" },
    { ...product, id: "n", name: "Ninho", color: "PINK" as const, createdAt: "2026-11-30" },
    { ...product, id: "u", name: "Uva", color: "PURPLE" as const, createdAt: "2026-11-01", active: false },
    { ...product, id: "k", name: "Kiwi", color: "GREEN" as const, createdAt: "2026-10-01", active: false },
  ];

  it("lists active products in catalog order with the current cost and no quantity", () => {
    expect(productionRows(products, undefined)).toEqual([
      { productId: "n", name: "Ninho", color: "PINK", quantity: "", unitCost: 300 },
      { productId: "m", name: "Maracujá", color: "YELLOW", quantity: "", unitCost: 300 },
    ]);
  });

  it("fills recorded quantities with their copied cost and keeps inactive products made that day", () => {
    const day = {
      entries: [
        { productId: "u", quantity: 7, unitCost: 250 },
        { productId: "n", quantity: 20, unitCost: 280 },
      ],
    };

    expect(productionRows(products, day)).toEqual([
      { productId: "u", name: "Uva", color: "PURPLE", quantity: "7", unitCost: 250 },
      { productId: "n", name: "Ninho", color: "PINK", quantity: "20", unitCost: 280 },
      { productId: "m", name: "Maracujá", color: "YELLOW", quantity: "", unitCost: 300 },
    ]);
  });
});

describe("readQuantities", () => {
  function form(entries: Record<string, string>): FormData {
    const data = new FormData();
    for (const [productId, value] of Object.entries(entries)) {
      data.set(quantityField(productId), value);
    }
    return data;
  }

  it("reads each quantity, blank as zero", () => {
    expect(readQuantities(form({ n: " 20 ", m: "" }), ["n", "m", "u"])).toEqual({
      entries: [
        { productId: "n", quantity: 20 },
        { productId: "m", quantity: 0 },
        { productId: "u", quantity: 0 },
      ],
      values: { n: "20", m: "", u: "" },
      errors: {},
    });
  });

  it.each(["-1", "2,5", "dez", "10000"])("rejects %s", (text) => {
    const result = readQuantities(form({ n: text, m: "3" }), ["n", "m"]);

    expect(result.entries).toBeUndefined();
    expect(result.errors).toEqual({ n: "Use um número inteiro de 0 a 9999." });
    expect(result.values).toEqual({ n: text, m: "3" });
  });
});
