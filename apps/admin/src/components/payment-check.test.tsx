import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { checkPaymentAction } from "@/app/(dashboard)/purchases/[id]/actions";
import type { Purchase } from "@/lib/purchases-api";

import { PaymentCheck } from "./payment-check";

vi.mock("@/app/(dashboard)/purchases/[id]/actions", () => ({ checkPaymentAction: vi.fn() }));

const unchecked: Purchase = {
  id: "u-1",
  customer: { id: "c-9", name: "Bia", accountId: null, email: null, phone: null, anonymous: true },
  purchasedOn: "2026-12-01",
  status: "ACTIVE",
  paymentStatus: "UNCHECKED",
  paidAt: null,
  items: [{ productId: "p-1", productName: "Dindin Uva", unitPrice: 300, stampValue: 70, quantity: 1 }],
  total: 300,
  stamps: 70,
  createdAt: "2026-12-01T15:00:00Z",
  updatedAt: "2026-12-01T15:00:00Z",
};

describe("PaymentCheck", () => {
  beforeEach(() => {
    vi.mocked(checkPaymentAction).mockReset();
  });

  it("marks an unchecked purchase as paid", async () => {
    vi.mocked(checkPaymentAction).mockResolvedValue({});
    render(<PaymentCheck purchase={unchecked} />);

    expect(screen.getByText("Não checada")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Marcar como paga" }));

    await waitFor(() => expect(checkPaymentAction).toHaveBeenCalled());
    expect(vi.mocked(checkPaymentAction).mock.calls[0].slice(0, 2)).toEqual(["u-1", "PAID"]);
  });

  it("shows when a paid purchase was checked and lets the check be undone", async () => {
    vi.mocked(checkPaymentAction).mockResolvedValue({ error: "Esta compra foi cancelada e não pode mais mudar." });
    render(<PaymentCheck purchase={{ ...unchecked, paymentStatus: "PAID", paidAt: "2026-12-02T18:00:00Z" }} />);

    expect(screen.getByText("Paga")).toBeInTheDocument();
    expect(screen.getByText("Conferido em 02/12/2026.")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Desfazer pagamento" }));

    expect(await screen.findByText("Esta compra foi cancelada e não pode mais mudar.")).toBeInTheDocument();
    expect(vi.mocked(checkPaymentAction).mock.calls[0].slice(0, 2)).toEqual(["u-1", "UNCHECKED"]);
  });
});
