import { describe, expect, it } from "vitest";

import {
  formatCardNumber,
  formatCardStamps,
  formatDate,
  formatDay,
  formatPhone,
  formatPrice,
  formatPriceInput,
  formatStampCount,
  formatStamps,
  parseHundredths,
  parseStamps,
} from "./format";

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

describe("formatPriceInput", () => {
  it.each([
    { cents: 0, text: "0,00" },
    { cents: 350, text: "3,50" },
    { cents: 123456, text: "1234,56" },
  ])("formats $cents cents as $text", ({ cents, text }) => {
    expect(formatPriceInput(cents)).toBe(text);
  });
});

describe("parseHundredths", () => {
  it.each([
    { text: "0", value: 0 },
    { text: "3", value: 300 },
    { text: "3,5", value: 350 },
    { text: "3.50", value: 350 },
    { text: " 0,7 ", value: 70 },
    { text: "1234,56", value: 123456 },
  ])("reads $text as $value", ({ text, value }) => {
    expect(parseHundredths(text)).toBe(value);
  });

  it.each(["", "abc", "-1", "3,555", "1.234,56", "3,", ",5"])("rejects %j", (text) => {
    expect(parseHundredths(text)).toBeUndefined();
  });
});

describe("formatStampCount", () => {
  it.each([
    { hundredths: 0, text: "0 carimbos" },
    { hundredths: 100, text: "1 carimbo" },
    { hundredths: 2000, text: "20 carimbos" },
  ])("formats $hundredths as $text", ({ hundredths, text }) => {
    expect(formatStampCount(hundredths)).toBe(text);
  });
});

describe("parseStamps", () => {
  it.each([
    { text: "0", value: 0 },
    { text: " 1 ", value: 100 },
    { text: "20", value: 2000 },
  ])("reads $text as $value", ({ text, value }) => {
    expect(parseStamps(text)).toBe(value);
  });

  it.each(["", "abc", "-1", "0,5", "1.5", "123456"])("rejects %j", (text) => {
    expect(parseStamps(text)).toBeUndefined();
  });
});

describe("formatCardNumber", () => {
  it.each([
    { cardNumber: 1, text: "#00001" },
    { cardNumber: 42, text: "#00042" },
    { cardNumber: 123456, text: "#123456" },
  ])("formats $cardNumber as $text", ({ cardNumber, text }) => {
    expect(formatCardNumber(cardNumber)).toBe(text);
  });
});

describe("formatDate", () => {
  it.each([
    { instant: "2026-11-30T15:00:00Z", text: "30/11/2026" },
    { instant: "2026-12-01T02:00:00Z", text: "30/11/2026" },
  ])("shows $instant in Brazilian time as $text", ({ instant, text }) => {
    expect(formatDate(instant)).toBe(text);
  });
});

describe("formatPhone", () => {
  it.each([
    { digits: "84998183984", text: "(84) 99818-3984" },
    { digits: "8433221100", text: "(84) 3322-1100" },
    { digits: "5584998183984", text: "+55 (84) 99818-3984" },
    { digits: "558433221100", text: "+55 (84) 3322-1100" },
    { digits: "123456789012", text: "123456789012" },
  ])("shows $digits as $text", ({ digits, text }) => {
    expect(formatPhone(digits)).toBe(text);
  });
});

describe("formatDay", () => {
  it.each([
    { day: "2026-11-20", text: "20/11/2026" },
    { day: "2026-01-01", text: "01/01/2026" },
    { day: "ontem", text: "ontem" },
  ])("shows $day as $text", ({ day, text }) => {
    expect(formatDay(day)).toBe(text);
  });
});

describe("formatCardStamps", () => {
  it.each([
    { stamps: 0, text: "0 de 10" },
    { stamps: 770, text: "7,7 de 10" },
    { stamps: 1000, text: "10 de 10" },
  ])("shows $stamps hundredths as $text", ({ stamps, text }) => {
    expect(formatCardStamps(stamps, 10)).toBe(text);
  });
});
