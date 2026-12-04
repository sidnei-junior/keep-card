import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { linkAccountAction } from "@/app/(dashboard)/cards/[id]/link/actions";
import { findCustomers } from "@/app/(dashboard)/cards/actions";

import { LinkAccountForm } from "./link-account-form";

vi.mock("@/app/(dashboard)/cards/actions", () => ({ findCustomers: vi.fn() }));
vi.mock("@/app/(dashboard)/cards/[id]/link/actions", () => ({ linkAccountAction: vi.fn() }));

const bia = { id: "c-9", name: "Bia Balcão", accountId: null, email: null, phone: null, anonymous: true };
const isabel = {
  id: "a-7",
  name: "Isabel",
  accountId: "a-7",
  email: "isabel@example.com",
  phone: "84998183984",
  anonymous: false,
};
const isabelLinked = { ...isabel, id: "c-3", name: "Isabel do balcão" };
const outraAnonima = { ...bia, id: "c-4", name: "Isabel sem conta" };

function search(text: string) {
  fireEvent.change(screen.getByRole("textbox", { name: "Buscar conta" }), { target: { value: text } });
}

describe("LinkAccountForm", () => {
  beforeEach(() => {
    vi.mocked(findCustomers).mockReset();
    vi.mocked(linkAccountAction).mockReset();
    vi.mocked(findCustomers).mockResolvedValue([isabelLinked, outraAnonima, isabel]);
  });

  it("lists each account once, without anonymous customers, and links the chosen one", async () => {
    vi.mocked(linkAccountAction).mockResolvedValue({});
    render(<LinkAccountForm customer={bia} />);
    expect(screen.getByRole("button", { name: "Vincular conta" })).toBeDisabled();

    search("isabel");
    const results = await screen.findByRole("list", { name: "Contas encontradas" });
    const options = within(results).getAllByRole("button");
    expect(options).toHaveLength(1);
    expect(options[0]).toHaveTextContent("Isabel");
    expect(options[0]).toHaveTextContent("isabel@example.com · (84) 99818-3984");
    fireEvent.click(options[0]);

    expect(screen.getByText("O vínculo é definitivo e não pode ser desfeito.")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Vincular conta" }));

    await waitFor(() => expect(linkAccountAction).toHaveBeenCalled());
    const [customerId, , submitted] = vi.mocked(linkAccountAction).mock.calls[0];
    expect(customerId).toBe("c-9");
    expect(submitted.get("accountId")).toBe("a-7");
  });

  it("goes back to searching after changing the account", async () => {
    render(<LinkAccountForm customer={bia} />);

    search("isabel");
    fireEvent.click(await screen.findByRole("button", { name: /isabel@example.com/ }));
    fireEvent.click(screen.getByRole("button", { name: "Trocar conta" }));

    expect(screen.getByRole("textbox", { name: "Buscar conta" })).toHaveValue("isabel");
  });

  it("shows the error from the server", async () => {
    vi.mocked(linkAccountAction).mockResolvedValue({ error: "Cliente ou conta não existe mais. Busque de novo." });
    render(<LinkAccountForm customer={bia} />);

    search("isabel");
    fireEvent.click(await screen.findByRole("button", { name: /isabel@example.com/ }));
    fireEvent.click(screen.getByRole("button", { name: "Vincular conta" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Cliente ou conta não existe mais.");
  });
});
