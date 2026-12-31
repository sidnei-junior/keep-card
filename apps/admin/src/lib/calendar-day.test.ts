import { describe, expect, it } from "vitest";

import { isCalendarDay } from "./calendar-day";

describe("isCalendarDay", () => {
  it.each([
    { text: "2026-12-15", valid: true },
    { text: "2028-02-29", valid: true },
    { text: "2026-02-30", valid: false },
    { text: "2026-13-01", valid: false },
    { text: "15/12/2026", valid: false },
    { text: "", valid: false },
  ])("answers $valid for '$text'", ({ text, valid }) => {
    expect(isCalendarDay(text)).toBe(valid);
  });
});
