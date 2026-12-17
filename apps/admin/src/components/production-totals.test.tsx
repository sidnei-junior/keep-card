import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { SalesSummary } from "@/lib/insights-api";
import type { ProductionInsights } from "@/lib/production-api";

import { ProductionTotals } from "./production-totals";

const summary = { month: "2026-12", revenue: 10_300 } as SalesSummary;

const production: ProductionInsights = {
  month: "2026-12",
  quantity: 60,
  cost: 18_000,
  batches: 2,
  stock: { quantity: 41, value: 12_300 },
  soldCost: 5700,
  days: [],
};

function renderTotals(change: Partial<ProductionInsights> = {}, running = true) {
  render(<ProductionTotals summary={summary} production={{ ...production, ...change }} running={running} />);
  return screen.getByLabelText("Resumo da produção");
}

describe("ProductionTotals", () => {
  it("shows what was made, the stock and the gross profit", () => {
    const totals = renderTotals();

    expect(totals).toHaveTextContent("Dindins produzidos60custo de R$ 180,00 em 2 lotes");
    expect(totals).toHaveTextContent("Estoque agora41 dindinsR$ 123,00 parados, a preço de custo");
    expect(totals).toHaveTextContent("Lucro brutoR$ 46,00faturamento − R$ 57,00 de custo do vendido");
  });

  it.each([
    { batches: 0, text: "Nenhuma produção anotada no mês" },
    { batches: 1, text: "em 1 lote" },
  ])("describes $batches batches", ({ batches, text }) => {
    expect(renderTotals({ batches })).toHaveTextContent(text);
  });

  it("names the stock of a past month by its end", () => {
    expect(renderTotals({}, false)).toHaveTextContent("Estoque no fim do mês");
  });

  it("warns when the stock is negative", () => {
    renderTotals({ stock: { quantity: -3, value: -900 } });

    expect(screen.getByText("-3 dindins")).toHaveClass("text-alert");
    expect(screen.getByText(/Confira as anotações de produção/u)).toBeInTheDocument();
  });
});
