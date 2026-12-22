import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { cancelPurchaseAction, editPurchaseAction } from "@/app/(dashboard)/purchases/[id]/actions";
import type { Purchase } from "@/lib/purchases-api";

import { EditPurchaseForm } from "./edit-purchase-form";

vi.mock("@/app/(dashboard)/purchases/[id]/actions", () => ({
  editPurchaseAction: vi.fn(),
  cancelPurchaseAction: vi.fn(),
}));

const purchase: Purchase = {
  id: "u-1",
  customer: { id: "c-9", name: "Bia", accountId: null, email: null, phone: null, anonymous: true },
  purchasedOn: "2026-12-01",
  status: "ACTIVE",
  paymentStatus: "UNCHECKED",
  paidAt: null,
  items: [{ productId: "p-old", productName: "Dindin Antigo", unitPrice: 250, stampValue: 50, quantity: 2 }],
  total: 500,
  stamps: 100,
  createdAt: "2026-12-01T15:00:00Z",
  updatedAt: "2026-12-01T15:00:00Z",
};
const products = [{ id: "p-1", name: "Dindin Uva", price: 300, stampValue: 70 }];

describe("EditPurchaseForm", () => {
  beforeEach(() => {
    vi.mocked(editPurchaseAction).mockReset();
    vi.mocked(cancelPurchaseAction).mockReset();
  });

  it("starts from the purchase, keeping copied values of retired products", () => {
    render(<EditPurchaseForm purchase={purchase} products={products} today="2026-12-04" />);

    expect(screen.getByRole("combobox", { name: "Produto 1" })).toHaveValue("p-old");
    expect(screen.getByRole("spinbutton", { name: "Quantidade 1" })).toHaveValue(2);
    expect(screen.getByLabelText("Data da compra")).toHaveValue("2026-12-01");
    expect(screen.getByText("R$ 5,00")).toBeInTheDocument();
    expect(screen.getByText("1 carimbo")).toBeInTheDocument();
  });

  it("saves the corrected items", async () => {
    vi.mocked(editPurchaseAction).mockResolvedValue({ error: "Esta compra foi cancelada e não pode mais mudar." });
    render(<EditPurchaseForm purchase={purchase} products={products} today="2026-12-04" />);

    fireEvent.change(screen.getByRole("combobox", { name: "Produto 1" }), { target: { value: "p-1" } });
    fireEvent.click(screen.getByRole("button", { name: "Salvar alterações" }));

    await waitFor(() => expect(editPurchaseAction).toHaveBeenCalled());
    const [id, , submitted] = vi.mocked(editPurchaseAction).mock.calls[0];
    expect(id).toBe("u-1");
    expect(submitted.get("customerId")).toBe("c-9");
    expect(submitted.getAll("productId")).toEqual(["p-1"]);
    expect(await screen.findByRole("alert")).toHaveTextContent("Esta compra foi cancelada");
  });

  it("asks for confirmation before cancelling", async () => {
    vi.mocked(cancelPurchaseAction).mockResolvedValue({ error: "Não foi possível conectar à API." });
    render(<EditPurchaseForm purchase={purchase} products={products} today="2026-12-04" />);

    fireEvent.click(screen.getByRole("button", { name: "Cancelar compra" }));
    fireEvent.click(screen.getByRole("button", { name: "Não cancelar" }));
    fireEvent.click(screen.getByRole("button", { name: "Cancelar compra" }));
    fireEvent.click(screen.getByRole("button", { name: "Sim, cancelar compra" }));

    await waitFor(() => expect(cancelPurchaseAction).toHaveBeenCalledWith("u-1", expect.anything(), expect.anything()));
    expect(await screen.findByRole("alert")).toHaveTextContent("Não foi possível conectar à API.");
  });
});
