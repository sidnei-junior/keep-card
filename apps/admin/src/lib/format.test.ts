import { describe, expect, it } from "vitest";

import { formatPrice, formatStamps } from "./format";

describe("formatPrice", () => {
  it.each([
    { cents: 0, text: "R$ 0,00" },
    { cents: 350, text: "R$ 3,50" },
    { cents: 123456, text: "R$ 1.234,56" },
  ])("formats $cents cents as $text", ({ cents, text }) => {
    expect(formatPrice(cents)).toBe(text);
  });
});

describe("formatStamps", () => {
  it.each([
    { hundredths: 0, text: "0" },
    { hundredths: 70, text: "0,7" },
    { hundredths: 100, text: "1" },
    { hundredths: 1025, text: "10,25" },
  ])("formats $hundredths hundredths as $text", ({ hundredths, text }) => {
    expect(formatStamps(hundredths)).toBe(text);
  });
});
