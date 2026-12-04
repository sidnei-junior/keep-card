import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { findCustomers } from "@/app/(dashboard)/cards/actions";
import { loadRewardsAction, redeemAction } from "@/app/(dashboard)/redemptions/actions";

import { RedeemForm } from "./redeem-form";

vi.mock("@/app/(dashboard)/cards/actions", () => ({ findCustomers: vi.fn() }));
vi.mock("@/app/(dashboard)/redemptions/actions", () => ({ loadRewardsAction: vi.fn(), redeemAction: vi.fn() }));

const isabel = { id: "c-1", name: "Isabel", accountId: "a-1", email: "isa@example.com", phone: null, anonymous: false };
const bia = { id: "c-9", name: "Bia", accountId: null, email: null, phone: null, anonymous: true };
const rewards = {
  available: 1100,
  rewards: [
    { productId: "p-2", name: "Picolé", cost: 1050, missing: 0 },
    { productId: "p-3", name: "Pote", cost: 5000, missing: 3900 },
  ],
};

async function chooseIsabel() {
  fireEvent.change(screen.getByRole("textbox", { name: "Cliente" }), { target: { value: "isa" } });
  const results = await screen.findByRole("list", { name: "Clientes encontrados" });
  expect(within(results).getByRole("button", { name: /Bia/ })).toBeDisabled();
  fireEvent.click(within(results).getByRole("button", { name: /Isabel/ }));
}

describe("RedeemForm", () => {
  beforeEach(() => {
    vi.mocked(findCustomers).mockReset().mockResolvedValue([isabel, bia]);
    vi.mocked(loadRewardsAction).mockReset().mockResolvedValue({ rewards });
    vi.mocked(redeemAction).mockReset();
  });

  it("shows the balance, which rewards are affordable and redeems one", async () => {
    vi.mocked(redeemAction).mockResolvedValue({
      redeemed: {
        customerName: "Isabel",
        productName: "Picolé",
        cost: 1050,
        cards: [
          { id: "k-1", number: 1, stamps: 800, redeemed: 800, stampCapacity: 10 },
          { id: "k-2", number: 2, stamps: 300, redeemed: 250, stampCapacity: 10 },
        ],
      },
    });
    render(<RedeemForm />);

    await chooseIsabel();

    expect(await screen.findByText("11")).toBeInTheDocument();
    expect(loadRewardsAction).toHaveBeenCalledWith("c-1");
    expect(screen.getByRole("radio", { name: /Pote/ })).toBeDisabled();
    expect(screen.getByText("50 carimbos · faltam 39")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("radio", { name: /Picolé/ }));
    fireEvent.click(screen.getByRole("button", { name: "Resgatar prêmio" }));

    const status = await screen.findByRole("status");
    expect(status).toHaveTextContent("Picolé resgatado para Isabel: −10,5 carimbos.");
    expect(within(status).getByRole("list", { name: "Cards do cliente" })).toHaveTextContent(
      "#00001 · 8 de 10 · 8 resgatados#00002 · 3 de 10 · 2,5 resgatados",
    );
    const submitted = vi.mocked(redeemAction).mock.calls[0][1];
    expect(submitted.get("customerId")).toBe("c-1");
    expect(submitted.get("productId")).toBe("p-2");

    fireEvent.click(screen.getByRole("button", { name: "Fazer outro resgate" }));
    expect(screen.getByRole("textbox", { name: "Cliente" })).toHaveValue("");
  });

  it("explains when the rewards cannot load and lets the admin change the customer", async () => {
    vi.mocked(loadRewardsAction).mockResolvedValue({ error: "Não foi possível conectar à API." });
    render(<RedeemForm />);

    await chooseIsabel();

    expect(await screen.findByRole("alert")).toHaveTextContent("Não foi possível conectar à API.");
    expect(screen.getByRole("button", { name: "Resgatar prêmio" })).toBeDisabled();
    fireEvent.click(screen.getByRole("button", { name: "Trocar cliente" }));
    expect(screen.getByRole("textbox", { name: "Cliente" })).toHaveValue("isa");
  });

  it("says when there are no rewards and shows refused redemptions in the toast", async () => {
    vi.mocked(loadRewardsAction).mockResolvedValueOnce({ rewards: { available: 0, rewards: [] } });
    vi.mocked(redeemAction).mockResolvedValue({ error: "Escolha o prêmio." });
    render(<RedeemForm />);

    await chooseIsabel();

    expect(await screen.findByText(/Nenhum prêmio ativo/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Resgatar prêmio" }));
    await waitFor(() => expect(screen.getByRole("alert")).toHaveTextContent("Escolha o prêmio."));
  });
});
