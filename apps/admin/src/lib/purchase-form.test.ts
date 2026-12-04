import { describe, expect, it } from "vitest";

import { purchaseTotals, readPurchaseForm, todayInStore, validatePurchase } from "./purchase-form";

function form(fields: [string, string][]): FormData {
  const data = new FormData();
  fields.forEach(([key, value]) => data.append(key, value));
  return data;
}

const today = "2026-12-04";
const products = [
  { id: "p-1", name: "Dindin Uva", price: 300, stampValue: 70 },
  { id: "p-2", name: "Dindin Ninho", price: 350, stampValue: 100 },
];

describe("todayInStore", () => {
  it.each([
    { instant: "2026-12-05T02:59:00Z", day: "2026-12-04" },
    { instant: "2026-12-05T03:00:00Z", day: "2026-12-05" },
  ])("counts $instant as $day in São Paulo", ({ instant, day }) => {
    expect(todayInStore(new Date(instant))).toBe(day);
  });
});

describe("validatePurchase", () => {
  it("reads the customer, day and lines in order", () => {
    const values = readPurchaseForm(
      form([
        ["customerId", "c-1"],
        ["purchasedOn", "2026-12-01"],
        ["productId", "p-1"],
        ["quantity", " 3 "],
        ["productId", "p-2"],
        ["quantity", "1"],
        ["productId", ""],
        ["quantity", ""],
      ]),
    );

    expect(validatePurchase(values, today)).toEqual({
      input: {
        customerId: "c-1",
        purchasedOn: "2026-12-01",
        items: [
          { productId: "p-1", quantity: 3 },
          { productId: "p-2", quantity: 1 },
        ],
      },
    });
  });

  it.each([
    {
      name: "no customer",
      customerId: "",
      lines: [["p-1", "1"]],
      day: today,
      error: "Escolha o cliente ou cadastre um cliente novo.",
    },
    { name: "no products", customerId: "c-1", lines: [], day: today, error: "Adicione pelo menos um produto." },
    {
      name: "a repeated product",
      customerId: "c-1",
      lines: [
        ["p-1", "1"],
        ["p-1", "2"],
      ],
      day: today,
      error: "Cada produto aparece uma vez. Ajuste a quantidade em vez de repetir.",
    },
    {
      name: "zero units",
      customerId: "c-1",
      lines: [["p-1", "0"]],
      day: today,
      error: "Informe quantidades de 1 a 999.",
    },
    {
      name: "a fraction",
      customerId: "c-1",
      lines: [["p-1", "1,5"]],
      day: today,
      error: "Informe quantidades de 1 a 999.",
    },
    { name: "no day", customerId: "c-1", lines: [["p-1", "1"]], day: "", error: "Informe a data da compra." },
    {
      name: "a future day",
      customerId: "c-1",
      lines: [["p-1", "1"]],
      day: "2026-12-05",
      error: "A data da compra não pode ser depois de hoje.",
    },
  ])("rejects $name", ({ customerId, lines, day, error }) => {
    const values = {
      customerId,
      purchasedOn: day,
      newCustomerName: "",
      newCustomerPhone: "",
      lines: lines.map(([productId, quantity]) => ({ productId, quantity })),
    };

    expect(validatePurchase(values, today)).toEqual({ error });
  });

  it("limits the number of products", () => {
    const lines = Array.from({ length: 51 }, (_, index) => ({ productId: `p-${index}`, quantity: "1" }));

    expect(
      validatePurchase(
        { customerId: "c-1", newCustomerName: "", newCustomerPhone: "", purchasedOn: today, lines },
        today,
      ).error,
    ).toBe("Use até 50 produtos por compra.");
  });
});

describe("purchaseTotals", () => {
  it("sums prices and stamps, ignoring unknown products and bad quantities", () => {
    const totals = purchaseTotals(
      [
        { productId: "p-1", quantity: "3" },
        { productId: "p-2", quantity: "1" },
        { productId: "p-9", quantity: "5" },
        { productId: "p-1", quantity: "x" },
      ],
      products,
    );

    expect(totals).toEqual({ total: 1250, stamps: 310 });
  });
});

describe("validatePurchase for a new customer", () => {
  const base = { customerId: "", purchasedOn: today, lines: [{ productId: "p-1", quantity: "1" }] };

  it.each([
    {
      name: "with a phone",
      fields: { newCustomerName: "Zeca", newCustomerPhone: "(84) 3322-1100" },
      buyer: { newCustomerName: "Zeca", newCustomerPhone: "(84) 3322-1100" },
    },
    {
      name: "without a phone",
      fields: { newCustomerName: "Zeca", newCustomerPhone: "" },
      buyer: { newCustomerName: "Zeca" },
    },
  ])("accepts a new customer $name", ({ fields, buyer }) => {
    expect(validatePurchase({ ...base, ...fields }, today).input).toEqual({
      ...buyer,
      purchasedOn: today,
      items: [{ productId: "p-1", quantity: 1 }],
    });
  });

  it.each([
    {
      fields: { newCustomerName: "99818", newCustomerPhone: "" },
      error: "Informe o nome do cliente novo, com até 120 caracteres.",
    },
    {
      fields: { newCustomerName: "Zeca", newCustomerPhone: "99818" },
      error: "Informe o telefone com DDD, por exemplo (84) 99818-3984.",
    },
  ])("rejects $fields", ({ fields, error }) => {
    expect(validatePurchase({ ...base, ...fields }, today)).toEqual({ error });
  });
});
