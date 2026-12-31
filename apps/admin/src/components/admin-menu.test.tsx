import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { requireAdmin } from "@/lib/auth";

import { AdminMenu, AdminMenuFallback } from "./admin-menu";

vi.mock("@/lib/auth", () => ({
  requireAdmin: vi.fn(() => Promise.resolve({ id: "a-1", name: "Admin", email: "admin@store.test", role: "ADMIN" })),
}));
vi.mock("@/app/login/actions", () => ({ logOut: vi.fn() }));

describe("AdminMenu", () => {
  it("shows the logged-in admin and a logout button", async () => {
    render(await AdminMenu());

    expect(screen.getByTestId("admin-name")).toHaveTextContent("Admin");
    expect(screen.getByText("admin@store.test")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Sair" })).toBeInTheDocument();
  });

  it("still offers to log out when the API cannot tell who is logged in", async () => {
    vi.mocked(requireAdmin).mockResolvedValueOnce(undefined);

    render(await AdminMenu());

    expect(screen.getByText("Não foi possível carregar sua conta.")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Sair" })).toBeInTheDocument();
  });

  it("renders a placeholder while loading", () => {
    const { container } = render(<AdminMenuFallback />);

    expect(container.firstChild).toHaveAttribute("aria-hidden", "true");
  });
});
