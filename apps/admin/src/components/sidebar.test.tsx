import { render, screen } from "@testing-library/react";
import { usePathname } from "next/navigation";
import { describe, expect, it, vi } from "vitest";

import { Sidebar } from "./sidebar";

vi.mock("next/navigation", () => ({ usePathname: vi.fn(() => "/") }));

describe("Sidebar", () => {
  it.each([
    { pathname: "/", current: "Painel", other: "Produtos" },
    { pathname: "/products", current: "Produtos", other: "Painel" },
    { pathname: "/products/p-1", current: "Produtos", other: "Painel" },
    { pathname: "/cards", current: "Cards", other: "Produtos" },
    { pathname: "/purchases/new", current: "Compras", other: "Cards" },
  ])("marks $current as the current page on $pathname", ({ pathname, current, other }) => {
    vi.mocked(usePathname).mockReturnValue(pathname);

    render(<Sidebar />);

    expect(screen.getByRole("link", { name: current })).toHaveAttribute("aria-current", "page");
    expect(screen.getByRole("link", { name: other })).not.toHaveAttribute("aria-current");
  });

  it.each(["Resgates"])("lists %s as coming soon", (section) => {
    render(<Sidebar />);

    expect(screen.getByText(section)).toHaveAttribute("aria-disabled", "true");
  });

  it("no longer lists stock", () => {
    render(<Sidebar />);

    expect(screen.queryByText("Estoque")).not.toBeInTheDocument();
  });
});
