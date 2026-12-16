import { render, screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { ProductionMonth } from "./production-month";

const production = {
  month: "2026-11",
  quantity: 30,
  cost: 9000,
  days: [
    { day: "2026-11-20", quantity: 20, cost: 6000, entries: [] },
    { day: "2026-11-02", quantity: 10, cost: 3000, entries: [] },
  ],
};

describe("ProductionMonth", () => {
  it("lists the month's days with links that keep the month, highlighting the open day", () => {
    render(<ProductionMonth production={production} day="2026-11-02" currentMonth="2026-12" />);

    const rows = screen.getAllByRole("row");
    expect(rows).toHaveLength(4);
    expect(within(rows[1]).getByRole("link", { name: "sex., 20/11" })).toHaveAttribute(
      "href",
      "/production?day=2026-11-20&month=2026-11",
    );
    expect(within(rows[1]).getByRole("cell", { name: "20" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "seg., 02/11" })).toHaveAttribute("aria-current", "date");
    expect(within(rows[3]).getByText("R$ 90,00")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Próximo mês" })).toHaveAttribute(
      "href",
      "/production?day=2026-11-02&month=2026-12",
    );
    expect(screen.getByRole("link", { name: "Mês anterior" })).toHaveAttribute(
      "href",
      "/production?day=2026-11-02&month=2026-10",
    );
  });

  it("explains an empty month and stops at the current one", () => {
    render(
      <ProductionMonth
        production={{ ...production, month: "2026-12", days: [] }}
        day="2026-12-15"
        currentMonth="2026-12"
      />,
    );

    expect(screen.getByText("Nenhuma produção anotada neste mês.")).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Próximo mês" })).not.toBeInTheDocument();
  });
});
