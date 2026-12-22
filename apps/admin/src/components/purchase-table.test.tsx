import { render, screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { Purchase } from "@/lib/purchases-api";

import { PurchaseTable } from "./purchase-table";

const bia = { id: "c-9", name: "Bia Balcão", accountId: null, email: null, phone: null, anonymous: true };

const purchases: Purchase[] = [
  {
    id: "u-2",
    customer: bia,
    purchasedOn: "2026-12-04",
    status: "ACTIVE",
    paymentStatus: "UNCHECKED",
    paidAt: null,
    items: [
      { productId: "p-1", productName: "Dindin Uva", unitPrice: 300, stampValue: 70, quantity: 3 },
      { productId: "p-2", productName: "Dindin Ninho", unitPrice: 350, stampValue: 100, quantity: 1 },
    ],
    total: 1250,
    stamps: 310,
    createdAt: "2026-12-04T15:00:00Z",
    updatedAt: "2026-12-04T15:00:00Z",
  },
  {
    id: "u-1",
    customer: bia,
    purchasedOn: "2026-11-20",
    status: "CANCELLED",
    paymentStatus: "PAID",
    paidAt: "2026-11-20T03:00:00Z",
    items: [{ productId: "p-1", productName: "Dindin Uva", unitPrice: 300, stampValue: 70, quantity: 1 }],
    total: 300,
    stamps: 70,
    createdAt: "2026-11-20T15:00:00Z",
    updatedAt: "2026-11-21T15:00:00Z",
  },
];

describe("PurchaseTable", () => {
  it("shows day, buyer, items, total and stamps, marking cancelled purchases", () => {
    render(<PurchaseTable purchases={purchases} />);

    const latest = screen.getByRole("row", { name: /04\/12\/2026/ });
    expect(within(latest).getByText("Bia Balcão")).toBeInTheDocument();
    expect(within(latest).getByText("3× Dindin Uva, 1× Dindin Ninho")).toBeInTheDocument();
    expect(within(latest).getByText("R$ 12,50")).toBeInTheDocument();
    expect(within(latest).getByText("3,1")).toBeInTheDocument();
    expect(within(latest).queryByText("Cancelada")).not.toBeInTheDocument();
    expect(within(latest).getByText("Não checada")).toBeInTheDocument();
    expect(within(latest).getByRole("link", { name: "04/12/2026" })).toHaveAttribute("href", "/purchases/u-2");

    const cancelled = screen.getByRole("row", { name: /20\/11\/2026/ });
    expect(within(cancelled).getByText("Cancelada")).toBeInTheDocument();
    expect(within(cancelled).queryByText("Paga")).not.toBeInTheDocument();
  });

  it("marks the purchases already checked as paid", () => {
    render(<PurchaseTable purchases={[{ ...purchases[0], paymentStatus: "PAID", paidAt: "2026-12-04T18:00:00Z" }]} />);

    const row = screen.getByRole("row", { name: /04\/12\/2026/ });
    expect(within(row).getByText("Paga")).toBeInTheDocument();
    expect(within(row).queryByText("Não checada")).not.toBeInTheDocument();
  });

  it("explains what to do when there are no purchases", () => {
    render(<PurchaseTable purchases={[]} />);

    expect(screen.getByRole("heading", { name: "Nenhuma compra ainda" })).toBeInTheDocument();
  });

  it("explains an empty filter in its own words", () => {
    render(<PurchaseTable purchases={[]} empty={{ title: "Nenhuma compra para conferir", detail: "Tudo pago." }} />);

    expect(screen.getByRole("heading", { name: "Nenhuma compra para conferir" })).toBeInTheDocument();
    expect(screen.getByText("Tudo pago.")).toBeInTheDocument();
  });
});
