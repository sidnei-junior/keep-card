import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { DayPicker } from "./day-picker";

const push = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ push }) }));

describe("DayPicker", () => {
  it.each([
    { picked: "2026-12-01", opened: "/production?day=2026-12-01" },
    { picked: "2026-12-16", opened: undefined },
    { picked: "", opened: undefined },
  ])("opens $opened when $picked is picked", ({ picked, opened }) => {
    push.mockReset();
    render(<DayPicker day="2026-12-15" today="2026-12-15" />);

    fireEvent.change(screen.getByLabelText("Dia"), { target: { value: picked } });

    if (opened) {
      expect(push).toHaveBeenCalledWith(opened, { scroll: false });
    } else {
      expect(push).not.toHaveBeenCalled();
    }
  });
});
