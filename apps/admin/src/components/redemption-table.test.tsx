import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { cancelRedemptionAction } from "@/app/(dashboard)/redemptions/actions";
import type { Redemption } from "@/lib/redemptions-api";

import { RedemptionTable } from "./redemption-table";

vi.mock("@/app/(dashboard)/redemptions/actions", () => ({ cancelRedemptionAction: vi.fn() }));

const isabel = { id: "c-1", name: "Isabel", accountId: "a-1", email: "isa@example.com", phone: null, anonymous: false };

const redemptions: Redemption[] = [
  {
    id: "r-2",
    customer: isabel,
    productId: "p-2",
    productName: "Picolé",
    cost: 1050,
    status: "ACTIVE",
    createdAt: "2026-12-04T15:00:00Z",
    updatedAt: "2026-12-04T15:00:00Z",
  },
  {
    id: "r-1",
    customer: isabel,
    productId: "p-3",
    productName: "Pote",
    cost: 5000,
    status: "CANCELLED",
    createdAt: "2026-12-03T15:00:00Z",
    updatedAt: "2026-12-03T16:00:00Z",
  },
];

describe("RedemptionTable", () => {
  it("lists redemptions and cancels an active one after confirming", async () => {
    vi.mocked(cancelRedemptionAction).mockResolvedValue({ error: "Este resgate já foi cancelado." });
    render(<RedemptionTable redemptions={redemptions} />);

    const active = screen.getByRole("row", { name: /04\/12\/2026/ });
    expect(within(active).getByText("10,5")).toBeInTheDocument();
    const cancelled = screen.getByRole("row", { name: /03\/12\/2026/ });
    expect(within(cancelled).getByText("Cancelado")).toBeInTheDocument();
    expect(within(cancelled).queryByRole("button")).not.toBeInTheDocument();

    fireEvent.click(within(active).getByRole("button", { name: "Cancelar resgate de Picolé" }));
    fireEvent.click(within(active).getByRole("button", { name: "Não" }));
    fireEvent.click(within(active).getByRole("button", { name: "Cancelar resgate de Picolé" }));
    fireEvent.click(within(active).getByRole("button", { name: "Sim, cancelar" }));

    await waitFor(() => expect(screen.getByRole("alert")).toHaveTextContent("Este resgate já foi cancelado."));
    expect(cancelRedemptionAction).toHaveBeenCalledWith("r-2", {}, expect.any(FormData));
  });

  it("explains an empty list", () => {
    render(<RedemptionTable redemptions={[]} />);

    expect(screen.getByRole("heading", { name: "Nenhum resgate ainda" })).toBeInTheDocument();
  });
});
