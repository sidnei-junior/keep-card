import { describe, expect, it } from "vitest";

import { colorNames, colorSwatches, isProductColor, nextColor, productColors } from "./product-colors";

describe("nextColor", () => {
  it.each([
    { name: "the first color for an empty catalog", used: [], color: "PINK" },
    { name: "the first unused color", used: ["PINK", "BLUE", "YELLOW"], color: "BROWN" },
    { name: "the least used color once all are taken", used: [...productColors, "PINK", "BLUE"], color: "BROWN" },
  ] as const)("picks $name", ({ used, color }) => {
    expect(nextColor([...used])).toBe(color);
  });
});

describe("isProductColor", () => {
  it.each([
    { value: "AQUA", valid: true },
    { value: "RED", valid: false },
    { value: "", valid: false },
    { value: undefined, valid: false },
  ])("tells whether $value is a palette color", ({ value, valid }) => {
    expect(isProductColor(value)).toBe(valid);
  });
});

it("names and paints every color", () => {
  for (const color of productColors) {
    expect(colorNames[color]).toBeTruthy();
    expect(colorSwatches[color]).toBe(`bg-flavour-${color.toLowerCase()}`);
  }
});
