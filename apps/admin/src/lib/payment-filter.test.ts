import { describe, expect, it } from "vitest";

import { choosePaymentFilter, paymentFilterHref, paymentStatusOf } from "./payment-filter";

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
    { filter: "all" as const, status: undefined, href: "/purchases" },
    { filter: "paid" as const, status: "PAID", href: "/purchases?payment=paid" },
    { filter: "unchecked" as const, status: "UNCHECKED", href: "/purchases?payment=unchecked" },
  ])("asks the API for $status and links $filter to $href", ({ filter, status, href }) => {
    expect(paymentStatusOf(filter)).toBe(status);
    expect(paymentFilterHref(filter)).toBe(href);
  });
});
