import { revalidatePath } from "next/cache";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { saveProduct } from "@/lib/products-api";

import { saveProductAction } from "./actions";

vi.mock("@/lib/products-api", () => ({ saveProduct: vi.fn() }));
vi.mock("next/cache", () => ({ revalidatePath: vi.fn() }));
vi.mock("next/navigation", () => ({
  redirect: vi.fn((path: string) => {
    throw new Error(`redirect:${path}`);
  }),
}));

const uva = {
  id: "p-1",
  name: "Dindin Uva",
  price: 300,
  stampValue: 100,
  rewardCost: null,
  active: true,
  color: "PINK" as const,
  productionCost: 180,
};

function form(entries: Record<string, string>): FormData {
  const data = new FormData();
  for (const [key, value] of Object.entries(entries)) {
    data.set(key, value);
  }
  return data;
}

const validFields = {
  name: "Dindin Uva",
  price: "3,00",
  stampValue: "1",
  active: "on",
  color: "PINK",
  productionCost: "1,80",
};

describe("saveProductAction", () => {
  beforeEach(() => {
    vi.mocked(saveProduct).mockReset();
    vi.mocked(revalidatePath).mockReset();
  });

  it.each([
    { name: "creates", fields: validFields, id: undefined },
    { name: "updates", fields: { ...validFields, id: "p-1" }, id: "p-1" },
  ])("$name the product and goes back to the list", async ({ fields, id }) => {
    vi.mocked(saveProduct).mockResolvedValue({ ok: true, product: uva });

    await expect(saveProductAction({}, form(fields))).rejects.toThrow("redirect:/products");
    expect(saveProduct).toHaveBeenCalledWith(
      {
        name: "Dindin Uva",
        price: 300,
        stampValue: 100,
        rewardCost: null,
        active: true,
        color: "PINK" as const,
        productionCost: 180,
      },
      id,
    );
    expect(revalidatePath).toHaveBeenCalledWith("/products");
  });

  it("returns field errors without calling the API", async () => {
    const state = await saveProductAction({}, form({ ...validFields, price: "abc" }));

    expect(state.fieldErrors).toEqual({ price: "Informe o preço em reais, por exemplo 3,50." });
    expect(state.values?.price).toBe("abc");
    expect(saveProduct).not.toHaveBeenCalled();
  });

  it("shows a name already in use on the name field", async () => {
    vi.mocked(saveProduct).mockResolvedValue({ ok: false, error: "name-taken" });

    const state = await saveProductAction({}, form(validFields));

    expect(state.fieldErrors).toEqual({ name: "Já existe um produto com este nome." });
  });

  it.each([
    { error: "invalid" as const, message: "Confira os campos e tente de novo." },
    { error: "not-found" as const, message: "Este produto não existe mais." },
    { error: "unavailable" as const, message: "Não foi possível conectar à API. Tente de novo em instantes." },
  ])("shows $error as a form message", async ({ error, message }) => {
    vi.mocked(saveProduct).mockResolvedValue({ ok: false, error });

    const state = await saveProductAction({}, form(validFields));

    expect(state.error).toBe(message);
    expect(state.values?.name).toBe("Dindin Uva");
    expect(revalidatePath).not.toHaveBeenCalled();
  });
});
