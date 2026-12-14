import { describe, expect, it } from "vitest";

import { chooseMonth, daysIn, formatMonth, formatMonthName, monthOf, shiftMonth } from "./months";

describe("months", () => {
  it.each([
    { instant: "2026-12-13T12:00:00Z", month: "2026-12" },
    { instant: "2026-12-01T02:59:00Z", month: "2026-11" },
    { instant: "2027-01-01T03:00:00Z", month: "2027-01" },
  ])("reads $instant as $month in São Paulo", ({ instant, month }) => {
    expect(monthOf(new Date(instant))).toBe(month);
  });

  it.each([
    { requested: "2026-11", chosen: "2026-11" },
    { requested: "2026-12", chosen: "2026-12" },
    { requested: "2027-01", chosen: "2026-12" },
    { requested: "2026-13", chosen: "2026-12" },
    { requested: "novembro", chosen: "2026-12" },
    { requested: ["2026-10", "2026-11"], chosen: "2026-12" },
    { requested: undefined, chosen: "2026-12" },
  ])("chooses $chosen for $requested", ({ requested, chosen }) => {
    expect(chooseMonth(requested, "2026-12")).toBe(chosen);
  });

  it.each([
    { month: "2026-12", by: 1, shifted: "2027-01" },
    { month: "2026-01", by: -1, shifted: "2025-12" },
    { month: "2026-11", by: 0, shifted: "2026-11" },
  ])("shifts $month by $by", ({ month, by, shifted }) => {
    expect(shiftMonth(month, by)).toBe(shifted);
  });

  it.each([
    { month: "2026-12", days: 31 },
    { month: "2026-11", days: 30 },
    { month: "2027-02", days: 28 },
    { month: "2028-02", days: 29 },
  ])("$month has $days days", ({ month, days }) => {
    expect(daysIn(month)).toBe(days);
  });

  it("names months in Portuguese", () => {
    expect(formatMonth("2026-12")).toBe("Dezembro 2026");
    expect(formatMonthName("2027-03")).toBe("março");
  });
});
