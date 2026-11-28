import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { fetchApiStatus } from "@/lib/api-health";

import { ApiStatus, ApiStatusFallback } from "./api-status";

vi.mock("@/lib/api-health", () => ({ fetchApiStatus: vi.fn() }));

describe("ApiStatus", () => {
  it.each([
    { status: "up" as const, text: "API online" },
    { status: "down" as const, text: "API offline" },
  ])("shows $text when the API is $status", async ({ status, text }) => {
    vi.mocked(fetchApiStatus).mockResolvedValue(status);

    render(await ApiStatus());

    expect(screen.getByRole("status")).toHaveTextContent(text);
    expect(screen.getByRole("status")).toHaveAttribute("data-status", status);
  });

  it("shows a checking message while loading", () => {
    render(<ApiStatusFallback />);

    expect(screen.getByText("Verificando API…")).toBeInTheDocument();
  });
});
