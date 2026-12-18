import { describe, expect, it } from "vitest";

import { queryOf } from "./query";

describe("queryOf", () => {
  it.each([
    [{ month: "2026-11" }, "month=2026-11"],
    [{ month: "2026-11", products: [] }, "month=2026-11"],
    [{ month: "2026-11", products: ["p-1", "p-2"] }, "month=2026-11&products=p-1,p-2"],
    [{ month: "2026-11", unit: "revenue", products: ["p 1"] }, "month=2026-11&unit=revenue&products=p+1"],
  ])("builds %j", (params, expected) => {
    expect(queryOf(params)).toBe(expected);
  });
});
