import { act, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { ErrorToast } from "./error-toast";

describe("ErrorToast", () => {
  afterEach(() => {
    vi.useRealTimers();
  });

  it("shows nothing without an error", () => {
    render(<ErrorToast state={{}} />);

    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("announces the error and closes on request", () => {
    render(<ErrorToast state={{ error: "Escolha o cliente." }} id="erro" />);

    expect(screen.getByRole("alert")).toHaveTextContent("Escolha o cliente.");
    expect(screen.getByRole("alert")).toHaveAttribute("id", "erro");

    fireEvent.click(screen.getByRole("button", { name: "Fechar aviso" }));
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("hides after a few seconds and shows the same error again on the next submission", () => {
    vi.useFakeTimers();
    const { rerender } = render(<ErrorToast state={{ error: "Escolha o cliente." }} />);

    act(() => vi.advanceTimersByTime(8000));
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();

    rerender(<ErrorToast state={{ error: "Escolha o cliente." }} />);
    expect(screen.getByRole("alert")).toHaveTextContent("Escolha o cliente.");
  });
});
