import { type ProductColor } from "./product-colors";

export type ProductionRow = {
  productId: string;
  name: string;
  color: ProductColor;
  quantity: string;
  unitCost: number;
};

type RowProduct = {
  id: string;
  name: string;
  color: ProductColor;
  active: boolean;
  createdAt: string;
  productionCost: number;
};

type RecordedDay = { entries: { productId: string; quantity: number; unitCost: number }[] };

const isoDay = /^\d{4}-\d{2}-\d{2}$/u;
const maxQuantity = 9999;
const wholeNumber = /^\d+$/u;
const shortDay = new Intl.DateTimeFormat("pt-BR", {
  weekday: "short",
  day: "2-digit",
  month: "2-digit",
  timeZone: "UTC",
});

export const quantityField = (productId: string) => `quantity-${productId}`;

function isCalendarDay(text: string): boolean {
  return isoDay.test(text) && new Date(`${text}T00:00:00Z`).toISOString().startsWith(text);
}

/** The day asked for in the URL; anything invalid or after today falls back to today. */
export function chooseDay(requested: string | string[] | undefined, today: string): string {
  return typeof requested === "string" && isCalendarDay(requested) && requested <= today ? requested : today;
}

/** `2026-12-15` reads as `ter., 15/12`. */
export function formatDay(day: string): string {
  return shortDay.format(new Date(`${day}T00:00:00Z`));
}

/**
 * One row per active product, plus inactive ones already recorded that day, in catalog order. Recorded products keep
 * the cost copied when they were saved; the others show the catalog's current cost.
 */
export function productionRows(products: RowProduct[], day: RecordedDay | undefined): ProductionRow[] {
  const recorded = new Map((day?.entries ?? []).map((entry) => [entry.productId, entry]));
  return products
    .filter((product) => product.active || recorded.has(product.id))
    .toSorted((a, b) => a.createdAt.localeCompare(b.createdAt))
    .map((product) => {
      const entry = recorded.get(product.id);
      return {
        productId: product.id,
        name: product.name,
        color: product.color,
        quantity: entry ? String(entry.quantity) : "",
        unitCost: entry?.unitCost ?? product.productionCost,
      };
    });
}

export type QuantityErrors = Record<string, string>;

/** Reads one quantity per product; a blank field means nothing was made. */
export function readQuantities(
  formData: FormData,
  productIds: string[],
): { entries?: { productId: string; quantity: number }[]; values: Record<string, string>; errors: QuantityErrors } {
  const values: Record<string, string> = {};
  const errors: QuantityErrors = {};
  const entries = productIds.map((productId) => {
    const text = String(formData.get(quantityField(productId)) ?? "").trim();
    values[productId] = text;
    const quantity = text === "" ? 0 : Number(text);
    if (text !== "" && (!wholeNumber.test(text) || quantity > maxQuantity)) {
      errors[productId] = `Use um número inteiro de 0 a ${maxQuantity}.`;
    }
    return { productId, quantity };
  });
  return Object.keys(errors).length > 0 ? { values, errors } : { entries, values, errors };
}
