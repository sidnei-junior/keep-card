import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { saveProductionAction } from "@/app/(dashboard)/production/actions";

import { ProductionForm } from "./production-form";

vi.mock("@/app/(dashboard)/production/actions", () => ({ saveProductionAction: vi.fn() }));

const rows = [
  { productId: "n", name: "Ninho", color: "PINK" as const, quantity: "20", unitCost: 300 },
  { productId: "m", name: "Maracujá", color: "YELLOW" as const, quantity: "", unitCost: 350 },
];

describe("ProductionForm", () => {
  beforeEach(() => {
    vi.mocked(saveProductionAction).mockReset();
  });

  it("shows one field per flavour with its recorded quantity and unit cost", () => {
    render(<ProductionForm day="2026-12-15" rows={rows} />);

    const list = screen.getByRole("list", { name: "Produção de ter., 15/12" });
    expect(within(list).getAllByRole("listitem")).toHaveLength(2);
    expect(screen.getByRole("textbox", { name: /Ninho/ })).toHaveValue("20");
    expect(screen.getByRole("textbox", { name: /Maracujá/ })).toHaveValue("");
    expect(screen.getByText("R$ 3,50 cada")).toBeInTheDocument();
  });

  it("reports the saved day", async () => {
    vi.mocked(saveProductionAction).mockResolvedValue({
      values: { n: "20", m: "4" },
      saved: { day: "2026-12-15", quantity: 24, cost: 7400 },
    });
    render(<ProductionForm day="2026-12-15" rows={rows} />);

    fireEvent.click(screen.getByRole("button", { name: "Salvar produção" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Produção de ter., 15/12 salva: 24 dindins, R$ 74,00.");
  });

  it("shows invalid quantities next to their field and API errors in a toast", async () => {
    vi.mocked(saveProductionAction).mockResolvedValue({
      values: { n: "abc", m: "" },
      errors: { n: "Use um número inteiro de 0 a 9999." },
      error: "Não foi possível conectar à API. Tente de novo em instantes.",
    });
    render(<ProductionForm day="2026-12-15" rows={rows} />);

    fireEvent.click(screen.getByRole("button", { name: "Salvar produção" }));

    const ninho = screen.getByRole("textbox", { name: /Ninho/ });
    await waitFor(() => expect(ninho).toHaveAttribute("aria-invalid", "true"));
    expect(ninho).toHaveAccessibleDescription("Use um número inteiro de 0 a 9999.");
    expect(screen.getByRole("alert")).toHaveTextContent("Não foi possível conectar à API.");
  });

  it("asks for a product when there is none", () => {
    render(<ProductionForm day="2026-12-15" rows={[]} />);

    expect(screen.getByText("Cadastre um produto ativo para anotar a produção.")).toBeInTheDocument();
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });
});
