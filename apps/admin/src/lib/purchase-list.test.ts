import { describe, expect, it } from "vitest";

import { choosePage, choosePurchaseDay, pageCount, purchasesHref } from "./purchase-list";

describe("purchase list", () => {
  it.each([
    { requested: undefined, page: 1 },
    { requested: "3", page: 3 },
    { requested: "0", page: 1 },
    { requested: "-2", page: 1 },
    { requested: "1.5", page: 1 },
    { requested: "dois", page: 1 },
    { requested: "1000000", page: 1 },
    { requested: ["2", "3"], page: 1 },
  ])("reads page $requested as $page", ({ requested, page }) => {
    expect(choosePage(requested)).toBe(page);
  });

  it.each([
    { requested: "2026-12-01", day: "2026-12-01" },
    { requested: "2026-12-15", day: "2026-12-15" },
    { requested: "2026-12-16", day: "" },
    { requested: "1999-12-31", day: "" },
    { requested: "2026-13-01", day: "" },
    { requested: "ontem", day: "" },
    { requested: ["2026-12-01"], day: "" },
    { requested: undefined, day: "" },
  ])("reads day $requested as '$day'", ({ requested, day }) => {
    expect(choosePurchaseDay(requested, "2026-12-15")).toBe(day);
  });

  it.each([
    { total: 0, pages: 1 },
    { total: 50, pages: 1 },
    { total: 51, pages: 2 },
    { total: 120, pages: 3 },
  ])("fits $total purchases in $pages pages", ({ total, pages }) => {
    expect(pageCount(total)).toBe(pages);
  });

  it.each([
    { view: {}, href: "/purchases" },
    { view: { payment: "all" as const, page: 1 }, href: "/purchases" },
    { view: { payment: "paid" as const }, href: "/purchases?payment=paid" },
    { view: { page: 2 }, href: "/purchases?page=2" },
    { view: { payment: "unchecked" as const, page: 3 }, href: "/purchases?payment=unchecked&page=3" },
    { view: { day: "2026-12-15" }, href: "/purchases?day=2026-12-15" },
    {
      view: { payment: "paid" as const, day: "2026-12-15", page: 2 },
      href: "/purchases?payment=paid&day=2026-12-15&page=2",
    },
  ])("links to $href", ({ view, href }) => {
    expect(purchasesHref(view)).toBe(href);
  });
});
