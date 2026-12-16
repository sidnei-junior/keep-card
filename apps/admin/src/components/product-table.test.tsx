import { render, screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { Product } from "@/lib/products-api";

import { ProductTable } from "./product-table";

const uva: Product = {
  id: "p-1",
  name: "Dindin Uva",
  price: 300,
  stampValue: 70,
  rewardCost: null,
  active: true,
  color: "PINK",
  productionCost: 180,
};
const morango: Product = {
  id: "p-2",
  name: "Dindin Morango",
  price: 350,
  stampValue: 100,
  rewardCost: 1000,
  active: false,
  color: "BLUE",
  productionCost: 250,
};

describe("ProductTable", () => {
  it("shows each product with formatted numbers and a link to edit it", () => {
    render(<ProductTable products={[uva, morango]} />);

    const uvaRow = screen.getByRole("row", { name: /Dindin Uva/ });
    expect(within(uvaRow).getByRole("link", { name: "Dindin Uva" })).toHaveAttribute("href", "/products/p-1");
    expect(within(uvaRow).getByText("R$ 3,00")).toBeInTheDocument();
    expect(within(uvaRow).getByText("0,7")).toBeInTheDocument();
    expect(within(uvaRow).getByText("—")).toBeInTheDocument();
    expect(within(uvaRow).getByText("Ativo")).toBeInTheDocument();

    const morangoRow = screen.getByRole("row", { name: /Dindin Morango/ });
    expect(within(morangoRow).getByText("10 carimbos")).toBeInTheDocument();
    expect(within(morangoRow).getByText("R$ 2,50")).toBeInTheDocument();
    expect(within(uvaRow).getByText("R$ 1,80")).toBeInTheDocument();
    expect(within(morangoRow).getByText("Inativo")).toBeInTheDocument();
  });

  it("explains what to do when there are no products", () => {
    render(<ProductTable products={[]} />);

    expect(screen.getByRole("heading", { name: "Nenhum produto ainda" })).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });
});
