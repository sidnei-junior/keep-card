import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { PaymentFilterNav } from "./payment-filter-nav";

describe("PaymentFilterNav", () => {
  it("links every payment filter and marks the chosen one", () => {
    render(<PaymentFilterNav chosen="unchecked" />);

    const nav = screen.getByRole("navigation", { name: "Filtrar por pagamento" });
    expect(nav).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Todas" })).toHaveAttribute("href", "/purchases");
    expect(screen.getByRole("link", { name: "Pagas" })).toHaveAttribute("href", "/purchases?payment=paid");
    expect(screen.getByRole("link", { name: "Não pagas" })).toHaveAttribute("aria-current", "page");
    expect(screen.getByRole("link", { name: "Todas" })).not.toHaveAttribute("aria-current");
  });

  it("keeps the chosen day", () => {
    render(<PaymentFilterNav chosen="all" day="2026-12-15" />);

    expect(screen.getByRole("link", { name: "Todas" })).toHaveAttribute("href", "/purchases?day=2026-12-15");
    expect(screen.getByRole("link", { name: "Pagas" })).toHaveAttribute(
      "href",
      "/purchases?payment=paid&day=2026-12-15",
    );
  });
});
