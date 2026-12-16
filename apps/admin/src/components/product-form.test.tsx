import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { saveProductAction } from "@/app/(dashboard)/products/actions";
import { emptyProduct } from "@/lib/product-form";

import { ProductForm } from "./product-form";

vi.mock("@/app/(dashboard)/products/actions", () => ({ saveProductAction: vi.fn() }));

const reward = {
  name: "Açaí",
  price: "12,00",
  stampValue: "3",
  isReward: true,
  rewardCost: "10",
  active: false,
  color: "AQUA" as const,
  productionCost: "1,80",
};

describe("ProductForm", () => {
  beforeEach(() => {
    vi.mocked(saveProductAction).mockReset();
  });

  it("starts empty and active for a new product", () => {
    render(<ProductForm initialValues={emptyProduct} />);

    expect(screen.getByLabelText("Nome")).toHaveValue("");
    expect(screen.getByLabelText("Ativo")).toBeChecked();
    expect(screen.queryByLabelText("Custo do prêmio (carimbos)")).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Cancelar" })).toHaveAttribute("href", "/products");
  });

  it("fills an existing product and keeps its id", () => {
    const { container } = render(<ProductForm id="p-9" initialValues={reward} />);

    expect(screen.getByLabelText("Nome")).toHaveValue("Açaí");
    expect(screen.getByLabelText("Preço (R$)")).toHaveValue("12,00");
    expect(screen.getByLabelText("Carimbos por unidade")).toHaveAccessibleDescription(
      "Use 0 para produtos que não dão carimbo.",
    );
    expect(screen.getByLabelText("Custo do prêmio (carimbos)")).toHaveValue("10");
    expect(screen.getByLabelText("Ativo")).not.toBeChecked();
    expect(container.querySelector('input[name="id"]')).toHaveValue("p-9");
  });

  it("shows the product color and production cost, and lets the admin pick another color", () => {
    render(<ProductForm id="p-9" initialValues={reward} />);

    expect(screen.getByRole("group", { name: "Cor" })).toBeInTheDocument();
    expect(screen.getAllByRole("radio")).toHaveLength(8);
    expect(screen.getByRole("radio", { name: "Verde-água" })).toBeChecked();
    expect(screen.getByLabelText("Custo de produção (R$)")).toHaveValue("1,80");

    fireEvent.click(screen.getByRole("radio", { name: "Lilás" }));
    expect(screen.getByRole("radio", { name: "Lilás" })).toBeChecked();
    expect(screen.getByRole("radio", { name: "Verde-água" })).not.toBeChecked();
  });

  it("shows the reward cost only while the product is a reward", () => {
    render(<ProductForm initialValues={emptyProduct} />);

    fireEvent.click(screen.getByLabelText("Pode ser resgatado como prêmio"));
    expect(screen.getByLabelText("Custo do prêmio (carimbos)")).toBeInTheDocument();

    fireEvent.click(screen.getByLabelText("Pode ser resgatado como prêmio"));
    expect(screen.queryByLabelText("Custo do prêmio (carimbos)")).not.toBeInTheDocument();
  });

  it("shows errors returned by the action next to their fields", async () => {
    vi.mocked(saveProductAction).mockResolvedValue({
      values: { ...emptyProduct, price: "abc" },
      fieldErrors: { price: "Informe o preço em reais, por exemplo 3,50." },
      error: "Não foi possível conectar à API. Tente de novo em instantes.",
    });
    render(<ProductForm initialValues={emptyProduct} />);

    fireEvent.click(screen.getByRole("button", { name: "Salvar" }));

    await waitFor(() => expect(screen.getByLabelText("Preço (R$)")).toHaveAttribute("aria-invalid", "true"));
    expect(screen.getByLabelText("Preço (R$)")).toHaveAccessibleDescription(
      "Informe o preço em reais, por exemplo 3,50.",
    );
    expect(screen.getByRole("alert")).toHaveTextContent("Não foi possível conectar à API.");
  });
});
