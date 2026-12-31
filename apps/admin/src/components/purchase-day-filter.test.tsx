import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { PurchaseDayFilter } from "./purchase-day-filter";

const push = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

const today = "2026-12-15";

describe("PurchaseDayFilter", () => {
  beforeEach(() => {
    push.mockReset();
  });

  it.each([
    { picked: "2026-12-01", opened: "/purchases?payment=paid&day=2026-12-01" },
    { picked: "", opened: "/purchases?payment=paid" },
    { picked: "2026-12-16", opened: undefined },
    { picked: "0202-12-01", opened: undefined },
  ])("opens $opened when '$picked' is picked", ({ picked, opened }) => {
    render(<PurchaseDayFilter payment="paid" day="2026-12-10" today={today} />);

    fireEvent.change(screen.getByLabelText("Dia"), { target: { value: picked } });

    if (opened) {
      expect(push).toHaveBeenCalledWith(opened, { scroll: false });
    } else {
      expect(push).not.toHaveBeenCalled();
    }
  });

  it("clears the day, keeping the payment filter", () => {
    const { rerender } = render(<PurchaseDayFilter payment="unchecked" day="2026-12-10" today={today} />);

    expect(screen.getByRole("link", { name: "Limpar dia" })).toHaveAttribute("href", "/purchases?payment=unchecked");

    rerender(<PurchaseDayFilter payment="unchecked" day="" today={today} />);

    expect(screen.getByLabelText("Dia")).toHaveValue("");
    expect(screen.queryByRole("link", { name: "Limpar dia" })).not.toBeInTheDocument();
  });
});
