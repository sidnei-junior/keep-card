import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { Sidebar } from "./sidebar";

describe("Sidebar", () => {
  it("marks the dashboard as the current page", () => {
    render(<Sidebar />);

    expect(screen.getByRole("link", { name: "Painel" })).toHaveAttribute("aria-current", "page");
  });

  it.each(["Produtos", "Estoque", "Cards", "Compras", "Prêmios"])("lists %s as coming soon", (section) => {
    render(<Sidebar />);

    expect(screen.getByText(section)).toHaveAttribute("aria-disabled", "true");
  });
});
