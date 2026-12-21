import { fireEvent, render, screen, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import type { SalesSummary } from "@/lib/insights-api";
import type { ProductionInsights } from "@/lib/production-api";

import { SalesPanel } from "./sales-panel";

const push = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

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
  rewards: { quantity: 0, cost: 0 },
  stock: { quantity: 21, value: 6300 },
  soldCost: 2700,
  days: [],
};

const stockOf = (quantity: number) => ({ quantity, value: quantity * 300 });

const charted: ProductionInsights = {
  ...production,
  days: [
    { day: "2026-12-01", made: [], rewards: { quantity: 0, cost: 0 }, stock: stockOf(-5) },
    {
      day: "2026-12-02",
      made: [
        { productId: "maracuja", quantity: 20, cost: 6000 },
        { productId: "nutella", quantity: 10, cost: 3000 },
      ],
      rewards: { quantity: 0, cost: 0 },
      stock: stockOf(25),
    },
    { day: "2026-12-03", made: [], rewards: { quantity: 2, cost: 600 }, stock: stockOf(25) },
    { day: "2026-12-04", made: [], rewards: { quantity: 0, cost: 0 }, stock: stockOf(25) },
    { day: "2026-12-05", made: [], rewards: { quantity: 1, cost: 250 }, stock: stockOf(-2) },
  ],
};

function renderPanel(
  change: Partial<SalesSummary> = {},
  withProduction?: ProductionInsights,
  chosen: string[] = [],
  ranking: SalesSummary = summary,
) {
  const shown = { ...summary, ...change };
  render(
    <SalesPanel
      summary={shown}
      ranking={chosen.length > 0 ? ranking : shown}
      options={flavours}
      flavours={flavours.filter(({ productId }) => chosen.length === 0 || chosen.includes(productId))}
      chosen={chosen}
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
    push.mockClear();
  });

  it("offers every flavour, all of them chosen by default", () => {
    renderPanel();

    const filter = screen.getByRole("group", { name: "Sabores" });
    expect(within(filter).getByRole("button", { name: "Todos" })).toHaveAttribute("aria-pressed", "true");
    expect(within(filter).getByRole("button", { name: "Nutella" })).toHaveAttribute("aria-pressed", "false");
  });

  it.each([
    [[], "Nutella", "/insights?month=2026-12&unit=quantity&products=nutella"],
    [["nutella"], "Maracujá", "/insights?month=2026-12&unit=quantity&products=nutella,maracuja"],
    [["nutella", "maracuja"], "Nutella", "/insights?month=2026-12&unit=quantity&products=maracuja"],
    [["nutella"], "Todos", "/insights?month=2026-12&unit=quantity"],
  ])("with %j chosen, pressing %s asks the server for the new choice", (chosen, button, href) => {
    renderPanel({}, undefined, chosen);

    fireEvent.click(screen.getByRole("button", { name: button }));

    expect(push).toHaveBeenCalledWith(href, { scroll: false });
  });

  it("keeps the filter when the unit or the month changes", () => {
    renderPanel({ month: "2026-11" }, undefined, ["nutella"]);

    fireEvent.click(screen.getByRole("button", { name: "R$" }));

    expect(window.location.search).toBe("?month=2026-11&unit=revenue&products=nutella");
    expect(screen.getByRole("link", { name: "Mês anterior" })).toHaveAttribute(
      "href",
      "/insights?month=2026-10&unit=revenue&products=nutella",
    );
    expect(screen.getByRole("link", { name: "Próximo mês" })).toHaveAttribute(
      "href",
      "/insights?month=2026-12&unit=revenue&products=nutella",
    );
  });

  it("ranks every flavour of the month and marks the chosen ones", () => {
    const filtered = { quantity: 5, revenue: 2200, days: summary.days.slice(0, 1) };
    renderPanel(filtered, undefined, ["nutella"]);

    expect(rankedNames()).toEqual(["1. Nutella, no filtro", "2. Maracujá"]);
    expect(screen.getByRole("row", { name: /Maracujá/u })).toHaveClass("text-ink-muted");
    expect(screen.getByLabelText("Resumo do mês")).toHaveTextContent("5");
  });

  it("explains a filter without sales", () => {
    renderPanel({ quantity: 0, revenue: 0, days: [] }, undefined, ["maracuja"]);

    expect(screen.getByRole("heading", { name: "Nenhuma venda destes sabores em dezembro" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Maracujá" })).toHaveAttribute("aria-pressed", "true");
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

  it("draws production and stock under the sales with one tooltip per day", () => {
    renderPanel({}, charted);

    expect(screen.getByRole("heading", { name: "Vendas, produção e estoque por dia" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Produção por dia" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Estoque no fim do dia" })).toBeInTheDocument();
    const made = screen.getByRole("button", {
      name: "Produção de 02/12 · quarta: 30 dindins · custo R$ 90,00. Nutella: 10, Maracujá: 20",
    });

    fireEvent.pointerEnter(made);

    const details = screen.getByTestId("day-details");
    expect(details).toHaveTextContent("02/12 · quarta");
    expect(details).toHaveTextContent("Vendido");
    expect(details).toHaveTextContent("Sem vendas");
    expect(details).toHaveTextContent("Produzido · 30 dindins · custo R$ 90,00");
    expect(details).toHaveTextContent("Estoque no fim do dia: 25 dindins · R$ 75,00");
  });

  it("shows a day from the stock line and flags a negative stock", () => {
    renderPanel({}, charted);

    fireEvent.pointerEnter(screen.getByTestId("stock-5"));

    const details = screen.getByTestId("day-details");
    expect(details).toHaveTextContent("05/12 · sábado");
    expect(details).toHaveTextContent("Vendido · 2 dindins · R$ 10,00");
    expect(details).toHaveTextContent("Sem produção");
    expect(screen.getByText(/Estoque no fim do dia: -2 dindins/u)).toHaveClass("text-alert");

    fireEvent.pointerLeave(screen.getByTestId("stock-5").parentElement?.parentElement as HTMLElement);
    expect(screen.queryByTestId("day-details")).not.toBeInTheDocument();
  });

  it("shows production in cost and stock at cost in money", () => {
    renderPanel({}, charted);
    fireEvent.click(screen.getByRole("button", { name: "R$" }));

    fireEvent.pointerEnter(screen.getByRole("button", { name: /^Produção de 02\/12/u }));

    expect(screen.getByTestId("day-details")).toHaveTextContent("R$ 60,00Maracujá");
    expect(screen.getByRole("cell", { name: "-R$ 6,00", hidden: true })).toBeInTheDocument();
  });

  it("stacks the rewards over the sales in units and gives their cost in the tooltip", () => {
    renderPanel({}, charted);

    expect(screen.getByRole("list", { name: "Sabores" })).toHaveTextContent("Brindes");
    const onlyRewards = screen.getByRole("button", {
      name: "03/12 · quinta: sem vendas + 2 dindins de brinde. Brindes: 2",
    });
    expect(
      screen.getByRole("button", {
        name: "05/12 · sábado: 2 dindins · R$ 10,00 + 1 dindin de brinde. Nutella: 2, Brindes: 1",
      }),
    ).toBeInTheDocument();

    fireEvent.pointerEnter(onlyRewards);

    const details = screen.getByTestId("day-details");
    expect(details).toHaveTextContent("Sem vendas");
    expect(details).toHaveTextContent("Brindes · 2 dindins · custo R$ 6,00");
  });

  it("leaves the rewards out of the bars of money", () => {
    renderPanel({}, charted);
    fireEvent.click(screen.getByRole("button", { name: "R$" }));

    expect(screen.queryByRole("button", { name: /^03\/12 · quinta/u })).not.toBeInTheDocument();
    expect(screen.getByRole("list", { name: "Sabores" })).not.toHaveTextContent("Brindes");
    const rewarded = screen.getByRole("rowheader", { name: "03/12", hidden: true }).closest("tr");
    expect(rewarded).toHaveTextContent("R$ 6,00");
  });

  it("adds production and stock to the table", () => {
    renderPanel({}, charted);

    const made = screen.getByRole("rowheader", { name: "02/12", hidden: true }).closest("tr");
    expect(made).toHaveTextContent("02/1200003025");
    const sold = screen.getByRole("rowheader", { name: "05/12", hidden: true }).closest("tr");
    expect(sold).toHaveTextContent("05/1220210-2");
    const rewarded = screen.getByRole("rowheader", { name: "03/12", hidden: true }).closest("tr");
    expect(rewarded).toHaveTextContent("03/120002025");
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
