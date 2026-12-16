import { describe, expect, it } from "vitest";

import { emptyProduct, readFormValues, toFormValues, validateProduct } from "./product-form";

function formData(entries: Record<string, string>): FormData {
  const data = new FormData();
  for (const [key, value] of Object.entries(entries)) {
    data.set(key, value);
  }
  return data;
}

const valid = { ...emptyProduct, name: "Dindin Uva", price: "3,00", productionCost: "1,80", stampValue: "1" };

describe("toFormValues", () => {
  it.each([
    {
      name: "a product",
      product: {
        id: "p-1",
        name: "Dindin Uva",
        price: 350,
        stampValue: 100,
        rewardCost: null,
        active: true,
        color: "PINK" as const,
        productionCost: 180,
      },
      values: {
        name: "Dindin Uva",
        price: "3,50",
        stampValue: "1",
        isReward: false,
        rewardCost: "",
        active: true,
        color: "PINK" as const,
        productionCost: "1,80",
      },
    },
    {
      name: "an inactive reward",
      product: {
        id: "p-2",
        name: "Açaí",
        price: 1200,
        stampValue: 300,
        rewardCost: 2000,
        active: false,
        color: "PINK" as const,
        productionCost: 180,
      },
      values: {
        name: "Açaí",
        price: "12,00",
        stampValue: "3",
        isReward: true,
        rewardCost: "20",
        active: false,
        color: "PINK" as const,
        productionCost: "1,80",
      },
    },
  ])("fills the form with $name", ({ product, values }) => {
    expect(toFormValues(product)).toEqual(values);
  });
});

describe("readFormValues", () => {
  it("reads text fields and checkboxes", () => {
    const values = readFormValues(
      formData({
        name: " Dindin ",
        price: "3",
        stampValue: "1",
        isReward: "on",
        rewardCost: "10",
        active: "on",
        color: "LILAC",
        productionCost: "1,80",
      }),
    );

    expect(values).toEqual({
      name: "Dindin",
      price: "3",
      stampValue: "1",
      isReward: true,
      rewardCost: "10",
      active: true,
      color: "LILAC",
      productionCost: "1,80",
    });
  });

  it("treats missing fields as empty and unchecked", () => {
    expect(readFormValues(new FormData())).toEqual({ ...emptyProduct, active: false, color: "" });
  });
});

describe("validateProduct", () => {
  it.each([
    {
      name: "a regular product",
      values: valid,
      input: {
        name: "Dindin Uva",
        price: 300,
        stampValue: 100,
        rewardCost: null,
        active: true,
        color: "PINK" as const,
        productionCost: 180,
      },
    },
    {
      name: "a reward that earns no stamps",
      values: { ...valid, stampValue: "0", isReward: true, rewardCost: "10", active: false },
      input: {
        name: "Dindin Uva",
        price: 300,
        stampValue: 0,
        rewardCost: 1000,
        active: false,
        color: "PINK" as const,
        productionCost: 180,
      },
    },
    {
      name: "a reward cost left over after unchecking",
      values: { ...valid, isReward: false, rewardCost: "abc" },
      input: {
        name: "Dindin Uva",
        price: 300,
        stampValue: 100,
        rewardCost: null,
        active: true,
        color: "PINK" as const,
        productionCost: 180,
      },
    },
  ])("accepts $name", ({ values, input }) => {
    expect(validateProduct(values)).toEqual({ input, fieldErrors: {} });
  });

  it.each([
    { name: "a blank name", values: { ...valid, name: "" }, field: "name" },
    { name: "a long name", values: { ...valid, name: "x".repeat(121) }, field: "name" },
    { name: "an invalid price", values: { ...valid, price: "três" }, field: "price" },
    { name: "a missing production cost", values: { ...valid, productionCost: "" }, field: "productionCost" },
    { name: "a negative production cost", values: { ...valid, productionCost: "-1" }, field: "productionCost" },
    { name: "an unknown color", values: { ...valid, color: "RED" as never }, field: "color" },
    { name: "a missing stamp value", values: { ...valid, stampValue: "" }, field: "stampValue" },
    { name: "a fractional stamp value", values: { ...valid, stampValue: "0,5" }, field: "stampValue" },
    { name: "a fractional reward cost", values: { ...valid, isReward: true, rewardCost: "10,5" }, field: "rewardCost" },
    { name: "a zero reward cost", values: { ...valid, isReward: true, rewardCost: "0" }, field: "rewardCost" },
    { name: "a missing reward cost", values: { ...valid, isReward: true, rewardCost: "" }, field: "rewardCost" },
  ])("rejects $name", ({ values, field }) => {
    const result = validateProduct(values);

    expect(result.input).toBeUndefined();
    expect(Object.keys(result.fieldErrors)).toEqual([field]);
  });
});
