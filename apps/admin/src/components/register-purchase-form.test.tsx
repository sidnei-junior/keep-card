import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { findCustomers } from "@/app/(dashboard)/cards/actions";
import { registerPurchaseAction } from "@/app/(dashboard)/purchases/actions";

import { RegisterPurchaseForm } from "./register-purchase-form";

vi.mock("@/app/(dashboard)/cards/actions", () => ({ findCustomers: vi.fn() }));
vi.mock("@/app/(dashboard)/purchases/actions", () => ({ registerPurchaseAction: vi.fn() }));

const products = [
  { id: "p-1", name: "Dindin Uva", price: 300, stampValue: 70 },
  { id: "p-2", name: "Dindin Ninho", price: 350, stampValue: 100 },
];
const bia = { id: "c-9", name: "Bia", accountId: null, email: null, phone: "84998183984", anonymous: true };

async function chooseBia() {
  fireEvent.change(screen.getByRole("textbox", { name: "Cliente" }), { target: { value: "#00004" } });
  const results = await screen.findByRole("list", { name: "Clientes encontrados" });
  fireEvent.click(within(results).getByRole("button", { name: /Bia/ }));
}

describe("RegisterPurchaseForm", () => {
  beforeEach(() => {
    vi.mocked(findCustomers).mockReset();
    vi.mocked(registerPurchaseAction).mockReset();
    vi.mocked(findCustomers).mockResolvedValue([bia]);
  });

  it("adds products, shows the totals and reports where the stamps landed", async () => {
    vi.mocked(registerPurchaseAction).mockResolvedValue({
      registered: {
        customerName: "Bia",
        stamps: 310,
        cards: [
          { id: "k-1", number: 1, stamps: 1000, redeemed: 0, stampCapacity: 10 },
          { id: "k-4", number: 4, stamps: 210, redeemed: 0, stampCapacity: 10 },
        ],
      },
    });
    render(<RegisterPurchaseForm products={products} today="2026-12-04" />);

    await chooseBia();
    expect(findCustomers).toHaveBeenCalledWith("#00004");
    fireEvent.change(screen.getByRole("combobox", { name: "Produto 1" }), { target: { value: "p-1" } });
    fireEvent.change(screen.getByRole("spinbutton", { name: "Quantidade 1" }), { target: { value: "3" } });
    fireEvent.click(screen.getByRole("button", { name: "Adicionar produto" }));
    fireEvent.change(screen.getByRole("combobox", { name: "Produto 2" }), { target: { value: "p-2" } });
    expect(screen.getByText("R$ 12,50")).toBeInTheDocument();
    expect(screen.getByText("3,1 carimbos")).toBeInTheDocument();
    expect(screen.getByLabelText("Data da compra")).toHaveValue("2026-12-04");

    fireEvent.click(screen.getByRole("button", { name: "Registrar compra" }));

    const status = await screen.findByRole("status");
    expect(status).toHaveTextContent("Compra registrada para Bia: +3,1 carimbos.");
    expect(within(status).getByRole("list", { name: "Cards do cliente" })).toHaveTextContent(
      "#00001 · 10 de 10 · cheio#00004 · 2,1 de 10",
    );
    const submitted = vi.mocked(registerPurchaseAction).mock.calls[0][1];
    expect(submitted.get("customerId")).toBe("c-9");
    expect(submitted.getAll("productId")).toEqual(["p-1", "p-2"]);
    expect(submitted.getAll("quantity")).toEqual(["3", "1"]);

    fireEvent.click(screen.getByRole("button", { name: "Registrar outra" }));
    expect(screen.getByRole("textbox", { name: "Cliente" })).toHaveValue("");
  });

  it("removes products and changes the customer", async () => {
    render(<RegisterPurchaseForm products={products} today="2026-12-04" />);

    fireEvent.click(screen.getByRole("button", { name: "Adicionar produto" }));
    fireEvent.click(screen.getByRole("button", { name: "Remover produto 1" }));
    expect(screen.queryByRole("combobox", { name: "Produto 2" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Remover/ })).not.toBeInTheDocument();
    expect(screen.getByText("0 carimbos")).toBeInTheDocument();

    await chooseBia();
    fireEvent.click(screen.getByRole("button", { name: "Trocar cliente" }));
    expect(screen.getByRole("textbox", { name: "Cliente" })).toHaveValue("#00004");
  });

  it("registers for a new customer, starting from the typed name", async () => {
    vi.mocked(findCustomers).mockResolvedValue([]);
    vi.mocked(registerPurchaseAction).mockResolvedValue({});
    render(<RegisterPurchaseForm products={products} today="2026-12-04" />);

    fireEvent.change(screen.getByRole("textbox", { name: "Cliente" }), { target: { value: "Zeca" } });
    fireEvent.click(screen.getByRole("button", { name: "Cliente novo" }));
    expect(screen.getByRole("textbox", { name: "Nome do cliente novo" })).toHaveValue("Zeca");
    fireEvent.change(screen.getByRole("textbox", { name: "Telefone (opcional)" }), {
      target: { value: "(84) 3322-1100" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Registrar compra" }));

    await waitFor(() => expect(registerPurchaseAction).toHaveBeenCalled());
    const submitted = vi.mocked(registerPurchaseAction).mock.calls[0][1];
    expect(submitted.get("newCustomerName")).toBe("Zeca");
    expect(submitted.get("newCustomerPhone")).toBe("(84) 3322-1100");
    expect(submitted.get("customerId")).toBeNull();

    fireEvent.click(screen.getByRole("button", { name: "Buscar cliente existente" }));
    expect(screen.getByRole("textbox", { name: "Cliente" })).toHaveValue("Zeca");
  });

  it("does not copy a phone or card number into the new customer's name", () => {
    render(<RegisterPurchaseForm products={products} today="2026-12-04" />);

    fireEvent.change(screen.getByRole("textbox", { name: "Cliente" }), { target: { value: "#00004" } });
    fireEvent.click(screen.getByRole("button", { name: "Cliente novo" }));

    expect(screen.getByRole("textbox", { name: "Nome do cliente novo" })).toHaveValue("");
  });

  it("shows the error from the server", async () => {
    vi.mocked(registerPurchaseAction).mockResolvedValue({ error: "Escolha o cliente." });
    render(<RegisterPurchaseForm products={products} today="2026-12-04" />);

    fireEvent.click(screen.getByRole("button", { name: "Registrar compra" }));

    await waitFor(() => expect(screen.getByRole("alert")).toHaveTextContent("Escolha o cliente."));
  });
});
