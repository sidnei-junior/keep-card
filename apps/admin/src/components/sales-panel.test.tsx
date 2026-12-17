import { fireEvent, render, screen, within } from "@testing-library/react";
import { beforeEach, describe, expect, it } from "vitest";

import type { SalesSummary } from "@/lib/insights-api";
import type { ProductionInsights } from "@/lib/production-api";

import { SalesPanel } from "./sales-panel";

const summary: SalesSummary = {
  month: "2026-12",
  quantity: 9,
  revenue: 6200,
  products: [
    { productId: "nutella", name: "Nutella", quantity: 5, revenue: 2200 },
    { productId: "maracuja", name: "Maracujá", quantity: 4, revenue: 4000 },
  ],
  days: [
    { day: "2026-12-05", sales: [{ productId: "nutella", quantity: 2, revenue: 1000 }] },
    {
      day: "2026-12-28",
      sales: [
        { productId: "maracuja", quantity: 4, revenue: 4000 },
        { productId: "nutella", quantity: 3, revenue: 1200 },
      ],
    },
  ],
  previous: { from: "2026-11-01", to: "2026-11-13", quantity: 18, revenue: 3100 },
};

const flavours = [
  { productId: "nutella", name: "Nutella", color: "bg-flavour-pink" },
  { productId: "maracuja", name: "Maracujá", color: "bg-flavour-blue" },
];

const production: ProductionInsights = {
  month: "2026-12",
  quantity: 30,
  cost: 9000,
  batches: 1,
  stock: { quantity: 21, value: 6300 },
  soldCost: 2700,
  days: [],
};

function renderPanel(change: Partial<SalesSummary> = {}, withProduction?: ProductionInsights) {
  const shown = { ...summary, ...change };
  render(
    <SalesPanel
      summary={shown}
      flavours={flavours}
      production={withProduction}
      currentMonth="2026-12"
      initialUnit="quantity"
    />,
  );
}

function rankedNames(): string[] {
  const table = screen.getByRole("table", { name: "Sabores do mês" });
  return within(table)
    .getAllByRole("rowheader")
    .map((row) => row.textContent);
}

describe("SalesPanel", () => {
  beforeEach(() => {
    window.history.replaceState(null, "", "/insights");
  });

  it("sums the month and compares it with the previous period", () => {
    renderPanel();

    const totals = screen.getByLabelText("Resumo do mês");
    expect(totals).toHaveTextContent("R$ 62,00+100% em relação a 1 a 13 de novembro");
    expect(totals).toHaveTextContent("9−50% em relação a 1 a 13 de novembro");
    expect(totals).toHaveTextContent("4,5 dindinsR$ 31,00 por dia, em 2 dias com venda");
  });

  it("adds the production row under the sales totals when it loads", () => {
    renderPanel({}, production);

    expect(screen.getByLabelText("Resumo da produção")).toHaveTextContent("Lucro brutoR$ 35,00");
  });

  it.each([
    { batches: 1, shown: true },
    { batches: 0, shown: false },
  ])("shows the production of a month without sales: $shown", ({ batches, shown }) => {
    renderPanel({ days: [], products: [], quantity: 0, revenue: 0 }, { ...production, batches });

    expect(screen.queryByLabelText("Resumo da produção") !== null).toBe(shown);
  });

  it.each([
    { quantity: 0, revenue: 0, text: "Sem dados do mês anterior" },
    { quantity: 9, revenue: 6200, text: "Igual a 1 a 13 de novembro" },
  ])("says $text", ({ quantity, revenue, text }) => {
    renderPanel({ previous: { ...summary.previous, quantity, revenue } });

    expect(screen.getAllByText(text)).toHaveLength(2);
  });

  it("switches between units and money everywhere and keeps the choice in the URL", () => {
    renderPanel();
    expect(rankedNames()).toEqual(["1. Nutella", "2. Maracujá"]);
    expect(screen.getByRole("button", { name: "Quantidade" })).toHaveAttribute("aria-pressed", "true");

    fireEvent.click(screen.getByRole("button", { name: "R$" }));

    expect(rankedNames()).toEqual(["1. Maracujá", "2. Nutella"]);
    expect(screen.getByRole("button", { name: "R$" })).toHaveAttribute("aria-pressed", "true");
    expect(screen.getByRole("button", { name: /^28\/12/u })).toHaveTextContent("R$ 52,00");
    expect(window.location.search).toBe("?month=2026-12&unit=revenue");
    expect(screen.getByRole("link", { name: "Mês anterior" })).toHaveAttribute(
      "href",
      "/insights?month=2026-11&unit=revenue",
    );
  });

  it.each([
    { day: "05/12 · sábado", name: "05/12 · sábado: 2 dindins · R$ 10,00. Nutella: 2" },
    { day: "28/12 · segunda", name: "28/12 · segunda: 7 dindins · R$ 52,00. Nutella: 3, Maracujá: 4" },
  ])("shows the details of $day on hover, focus and touch", ({ day, name }) => {
    renderPanel();
    const bar = screen.getByRole("button", { name });
    expect(screen.queryByTestId("day-details")).not.toBeInTheDocument();

    fireEvent.pointerEnter(bar);
    expect(screen.getByTestId("day-details")).toHaveTextContent(day);
    fireEvent.keyDown(bar, { key: "Escape" });
    expect(screen.queryByTestId("day-details")).not.toBeInTheDocument();

    fireEvent.focus(bar);
    expect(screen.getByTestId("day-details")).toBeInTheDocument();
    fireEvent.blur(bar);
    expect(screen.queryByTestId("day-details")).not.toBeInTheDocument();

    fireEvent.click(bar);
    expect(screen.getByTestId("day-details")).toBeInTheDocument();
  });

  it("offers the chart as a table", () => {
    renderPanel();

    const row = screen.getByRole("rowheader", { name: "05/12", hidden: true }).closest("tr");
    expect(row).toHaveTextContent("05/12202");
  });

  it("warns that averages over few days are weak", () => {
    renderPanel();

    expect(screen.getByText(/Ainda são poucos dias com venda/u)).toBeInTheDocument();
    expect(screen.getAllByText("sem venda")).toHaveLength(5);
  });

  it("trusts the averages of a full month", () => {
    const days = Array.from({ length: 14 }, (_, index) => ({
      ...summary.days[0],
      day: `2026-12-${String(index + 1).padStart(2, "0")}`,
    }));
    renderPanel({ days });

    expect(screen.getByText("Só conta os dias com venda.")).toBeInTheDocument();
  });

  it("explains an empty month and lets the admin leave it", () => {
    renderPanel({ month: "2026-11", quantity: 0, revenue: 0, products: [], days: [] });

    expect(screen.getByRole("heading", { name: "Nenhuma venda em novembro" })).toBeInTheDocument();
    expect(screen.queryByText("Vendas por dia")).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Próximo mês" })).toHaveAttribute(
      "href",
      "/insights?month=2026-12&unit=quantity",
    );
  });

  it("does not go past the current month", () => {
    renderPanel();

    expect(screen.queryByRole("link", { name: "Próximo mês" })).not.toBeInTheDocument();
  });
});
