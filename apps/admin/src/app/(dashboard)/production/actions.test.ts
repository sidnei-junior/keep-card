import { revalidatePath } from "next/cache";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { saveProductionDay } from "@/lib/production-api";

import { saveProductionAction } from "./actions";

vi.mock("@/lib/production-api", () => ({ saveProductionDay: vi.fn() }));
vi.mock("next/cache", () => ({ revalidatePath: vi.fn() }));

function form(quantities: Record<string, string>): FormData {
  const data = new FormData();
  data.set("day", "2026-12-15");
  for (const [productId, quantity] of Object.entries(quantities)) {
    data.append("productId", productId);
    data.set(`quantity-${productId}`, quantity);
  }
  return data;
}

describe("saveProductionAction", () => {
  beforeEach(() => {
    vi.mocked(saveProductionDay).mockReset();
    vi.mocked(revalidatePath).mockReset();
  });

  it("saves the whole day and reports its totals", async () => {
    vi.mocked(saveProductionDay).mockResolvedValue({
      ok: true,
      day: { day: "2026-12-15", quantity: 20, cost: 6000, entries: [] },
    });

    const state = await saveProductionAction({}, form({ n: "20", m: "" }));

    expect(saveProductionDay).toHaveBeenCalledWith("2026-12-15", [
      { productId: "n", quantity: 20 },
      { productId: "m", quantity: 0 },
    ]);
    expect(revalidatePath).toHaveBeenCalledWith("/production");
    expect(state).toEqual({ values: { n: "20", m: "" }, saved: { day: "2026-12-15", quantity: 20, cost: 6000 } });
  });

  it("keeps invalid quantities on the form without calling the API", async () => {
    const state = await saveProductionAction({}, form({ n: "abc" }));

    expect(saveProductionDay).not.toHaveBeenCalled();
    expect(state.errors).toEqual({ n: "Use um número inteiro de 0 a 9999." });
  });

  it.each([
    { error: "future" as const, message: "Não dá para anotar a produção de um dia que ainda não chegou." },
    { error: "unavailable" as const, message: "Não foi possível conectar à API. Tente de novo em instantes." },
  ])("explains $error", async ({ error, message }) => {
    vi.mocked(saveProductionDay).mockResolvedValue({ ok: false, error });

    const state = await saveProductionAction({}, form({ n: "1" }));

    expect(state).toEqual({ values: { n: "1" }, error: message });
    expect(revalidatePath).not.toHaveBeenCalled();
  });
});
