import { render, screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { Card } from "@/lib/cards-api";

import { CardTable } from "./card-table";

const cards: Card[] = [
  {
    id: "k-2",
    number: 2,
    issuedAt: "2026-11-30T15:00:00Z",
    stamps: 770,
    redeemed: 500,
    stampCapacity: 10,
    customer: { id: "c-1", name: "Ana", accountId: "c-1", email: "ana@example.com", phone: null, anonymous: false },
  },
  {
    id: "k-1",
    number: 1,
    issuedAt: "2026-11-29T15:00:00Z",
    stamps: 0,
    redeemed: 0,
    stampCapacity: 10,
    customer: { id: "c-2", name: "Bia", accountId: null, email: null, phone: "84998183984", anonymous: true },
  },
];

describe("CardTable", () => {
  it("shows padded numbers, owners and whether they have an account", () => {
    render(<CardTable cards={cards} />);

    const anaRow = screen.getByRole("row", { name: /#00002/ });
    expect(within(anaRow).getByText("Ana")).toBeInTheDocument();
    expect(within(anaRow).getByText("ana@example.com")).toBeInTheDocument();
    expect(within(anaRow).getByText("30/11/2026")).toBeInTheDocument();
    expect(within(anaRow).getByText("7,7 de 10")).toBeInTheDocument();
    expect(within(anaRow).getByText("5 resgatados")).toBeInTheDocument();

    const biaRow = screen.getByRole("row", { name: /#00001/ });
    expect(within(biaRow).getByText("Sem conta")).toBeInTheDocument();
    expect(within(biaRow).getByText("(84) 99818-3984")).toBeInTheDocument();
    expect(within(biaRow).getByRole("link", { name: "Vincular conta" })).toHaveAttribute("href", "/cards/k-1/link");
    expect(within(anaRow).queryByRole("link", { name: "Vincular conta" })).not.toBeInTheDocument();
  });

  it("explains what to do when there are no cards", () => {
    render(<CardTable cards={[]} />);

    expect(screen.getByRole("heading", { name: "Nenhum card ainda" })).toBeInTheDocument();
  });
});
