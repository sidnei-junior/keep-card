import { render, screen } from "@testing-library/react";
import { usePathname } from "next/navigation";
import { describe, expect, it, vi } from "vitest";

import { Sidebar } from "./sidebar";

vi.mock("next/navigation", () => ({ usePathname: vi.fn(() => "/") }));

describe("Sidebar", () => {
  it.each([
    { pathname: "/purchases", current: "Compras", other: "Painel" },
    { pathname: "/insights", current: "Painel", other: "Compras" },
    { pathname: "/products", current: "Produtos", other: "Painel" },
    { pathname: "/products/p-1", current: "Produtos", other: "Painel" },
    { pathname: "/cards", current: "Cards", other: "Produtos" },
    { pathname: "/purchases/new", current: "Compras", other: "Cards" },
    { pathname: "/redemptions/new", current: "Resgates", other: "Compras" },
  ])("marks $current as the current page on $pathname", ({ pathname, current, other }) => {
    vi.mocked(usePathname).mockReturnValue(pathname);

    render(<Sidebar />);

    expect(screen.getByRole("link", { name: current })).toHaveAttribute("aria-current", "page");
    expect(screen.getByRole("link", { name: other })).not.toHaveAttribute("aria-current");
  });

  it("lists purchases first and the panel next", () => {
    render(<Sidebar />);

    expect(screen.getAllByRole("link").map((link) => link.textContent)).toEqual([
      "keep·card",
      "Compras",
      "Painel",
      "Produção",
      "Produtos",
      "Cards",
      "Resgates",
    ]);
  });

  it("no longer lists stock or upcoming sections", () => {
    render(<Sidebar />);

    expect(screen.queryByText("Estoque")).not.toBeInTheDocument();
    expect(screen.queryByText("em breve")).not.toBeInTheDocument();
  });
});
