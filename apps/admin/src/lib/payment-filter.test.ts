import { describe, expect, it } from "vitest";

import { choosePaymentFilter, paymentStatusOf } from "./payment-filter";

describe("payment filter", () => {
  it.each([
    { requested: undefined, filter: "all" },
    { requested: "paid", filter: "paid" },
    { requested: "unchecked", filter: "unchecked" },
    { requested: "PAID", filter: "all" },
    { requested: ["paid", "unchecked"], filter: "all" },
  ])("reads $requested as $filter", ({ requested, filter }) => {
    expect(choosePaymentFilter(requested)).toBe(filter);
  });

  it.each([
    { filter: "all" as const, status: undefined },
    { filter: "paid" as const, status: "PAID" },
    { filter: "unchecked" as const, status: "UNCHECKED" },
  ])("asks the API for $status when $filter is chosen", ({ filter, status }) => {
    expect(paymentStatusOf(filter)).toBe(status);
  });
});
