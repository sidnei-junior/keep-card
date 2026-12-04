import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { findCustomers, issueCardAction } from "@/app/(dashboard)/cards/actions";

import { IssueCardForm } from "./issue-card-form";

vi.mock("@/app/(dashboard)/cards/actions", () => ({ findCustomers: vi.fn(), issueCardAction: vi.fn() }));

const ana = { id: "c-1", name: "Ana Conta", accountId: "c-1", email: "ana@example.com", phone: null, anonymous: false };
const anaBalcao = {
  id: "c-2",
  name: "Ana Balcão",
  accountId: null,
  email: null,
  phone: "84998183984",
  anonymous: true,
};

function typeName(text: string) {
  fireEvent.change(screen.getByRole("textbox", { name: "Nome do cliente" }), { target: { value: text } });
}

describe("IssueCardForm", () => {
  beforeEach(() => {
    vi.mocked(findCustomers).mockReset();
    vi.mocked(issueCardAction).mockReset();
    vi.mocked(findCustomers).mockResolvedValue([ana, anaBalcao]);
  });

  it("offers matching customers and issues to the chosen one", async () => {
    vi.mocked(issueCardAction).mockResolvedValue({ issued: { number: 42, customerName: "Ana Conta" } });
    render(<IssueCardForm />);

    typeName("ana");
    const results = await screen.findByRole("list", { name: "Clientes encontrados" });
    expect(findCustomers).toHaveBeenCalledWith("ana");
    expect(within(results).getByText("sem conta · (84) 99818-3984")).toBeInTheDocument();
    fireEvent.click(within(results).getByRole("button", { name: /Ana Conta/ }));

    expect(screen.getByText("ana@example.com", { exact: false })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Emitir card" }));

    expect(await screen.findByRole("status")).toHaveTextContent("#00042");
    const submitted = vi.mocked(issueCardAction).mock.calls[0][1];
    expect(submitted.get("customerId")).toBe("c-1");
  });

  it("issues to a new customer when none is chosen", async () => {
    vi.mocked(issueCardAction).mockResolvedValue({ issued: { number: 7, customerName: "Zeca" } });
    vi.mocked(findCustomers).mockResolvedValue([]);
    render(<IssueCardForm />);

    typeName("Zeca");
    fireEvent.change(screen.getByRole("textbox", { name: "Telefone (opcional)" }), {
      target: { value: "(84) 99818-3984" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Emitir para cliente novo" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Card emitido para Zeca");
    const submitted = vi.mocked(issueCardAction).mock.calls[0][1];
    expect(submitted.get("customerName")).toBe("Zeca");
    expect(submitted.get("customerPhone")).toBe("(84) 99818-3984");
    expect(submitted.get("customerId")).toBeNull();
  });

  it("goes back to searching after changing the chosen customer", async () => {
    render(<IssueCardForm />);

    typeName("ana");
    fireEvent.click(await screen.findByRole("button", { name: /Ana Balcão/ }));
    fireEvent.click(screen.getByRole("button", { name: "Trocar cliente" }));

    expect(screen.getByRole("textbox", { name: "Nome do cliente" })).toHaveValue("ana");
  });

  it("does not search one letter", async () => {
    render(<IssueCardForm />);

    typeName("a");

    await new Promise((resolve) => setTimeout(resolve, 400));
    expect(findCustomers).not.toHaveBeenCalled();
  });

  it("shows errors and starts over after issuing", async () => {
    vi.mocked(issueCardAction)
      .mockResolvedValueOnce({ error: "Informe o nome do cliente ou escolha um da lista." })
      .mockResolvedValueOnce({ issued: { number: 8, customerName: "Zeca" } });
    render(<IssueCardForm />);

    fireEvent.click(screen.getByRole("button", { name: "Emitir para cliente novo" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Informe o nome do cliente");
    expect(screen.getByRole("textbox", { name: "Nome do cliente" })).toHaveAccessibleDescription(
      "Informe o nome do cliente ou escolha um da lista.",
    );

    typeName("Zeca");
    fireEvent.click(screen.getByRole("button", { name: "Emitir para cliente novo" }));
    fireEvent.click(await screen.findByRole("button", { name: "Emitir outro" }));

    await waitFor(() => expect(screen.getByRole("textbox", { name: "Nome do cliente" })).toHaveValue(""));
    expect(screen.getByRole("link", { name: "Cancelar" })).toHaveAttribute("href", "/cards");
  });
});
