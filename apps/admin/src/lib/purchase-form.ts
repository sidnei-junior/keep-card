import type { PurchaseError } from "./purchases-api";

export type ProductOption = { id: string; name: string; price: number; stampValue: number };

export type PurchaseLine = { productId: string; quantity: number };

export type PurchaseBuyer = { customerId: string } | { newCustomerName: string; newCustomerPhone?: string };

export type PurchaseInput = PurchaseBuyer & { purchasedOn: string; items: PurchaseLine[] };

const maxNameLength = 120;
const minPhoneDigits = 10;
const maxPhoneDigits = 13;
const letter = /\p{L}/u;

function buyerOf(form: ReturnType<typeof readPurchaseForm>): { buyer?: PurchaseBuyer; error?: string } {
  if (form.customerId) {
    return { buyer: { customerId: form.customerId } };
  }
  const name = form.newCustomerName;
  if (!name) {
    return { error: "Escolha o cliente ou cadastre um cliente novo." };
  }
  if (name.length > maxNameLength || !letter.test(name)) {
    return { error: `Informe o nome do cliente novo, com até ${maxNameLength} caracteres.` };
  }
  const phone = form.newCustomerPhone;
  const phoneDigits = phone.replace(/\D/gu, "").length;
  if (phone && (phoneDigits < minPhoneDigits || phoneDigits > maxPhoneDigits)) {
    return { error: "Informe o telefone com DDD, por exemplo (84) 99818-3984." };
  }
  return { buyer: { newCustomerName: name, ...(phone && { newCustomerPhone: phone }) } };
}

export const maxQuantity = 999;
export const maxLines = 50;

const storeDay = new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" });
const wholeNumber = /^\d+$/u;
const isoDay = /^\d{4}-\d{2}-\d{2}$/u;

/** Today in the store's time zone as `YYYY-MM-DD`, the format of date inputs and of the API. */
export function todayInStore(now: Date = new Date()): string {
  return storeDay.format(now);
}

export function readPurchaseForm(formData: FormData): {
  customerId: string;
  newCustomerName: string;
  newCustomerPhone: string;
  purchasedOn: string;
  lines: { productId: string; quantity: string }[];
} {
  const productIds = formData.getAll("productId").map(String);
  const quantities = formData.getAll("quantity").map(String);
  return {
    customerId: String(formData.get("customerId") ?? ""),
    newCustomerName: String(formData.get("newCustomerName") ?? "").trim(),
    newCustomerPhone: String(formData.get("newCustomerPhone") ?? "").trim(),
    purchasedOn: String(formData.get("purchasedOn") ?? ""),
    lines: productIds.map((productId, index) => ({ productId, quantity: (quantities[index] ?? "").trim() })),
  };
}

/** Checks what the API would refuse, so the admin gets a message in Portuguese before any request. */
export function validatePurchase(
  form: ReturnType<typeof readPurchaseForm>,
  today: string,
): { input?: PurchaseInput; error?: string } {
  const { buyer, error } = buyerOf(form);
  if (!buyer) {
    return { error };
  }
  const lines = form.lines.filter((line) => line.productId);
  if (lines.length === 0) {
    return { error: "Adicione pelo menos um produto." };
  }
  if (lines.length > maxLines) {
    return { error: `Use até ${maxLines} produtos por compra.` };
  }
  if (new Set(lines.map((line) => line.productId)).size !== lines.length) {
    return { error: "Cada produto aparece uma vez. Ajuste a quantidade em vez de repetir." };
  }
  const items: PurchaseLine[] = [];
  for (const line of lines) {
    const quantity = Number(line.quantity);
    if (!wholeNumber.test(line.quantity) || quantity < 1 || quantity > maxQuantity) {
      return { error: `Informe quantidades de 1 a ${maxQuantity}.` };
    }
    items.push({ productId: line.productId, quantity });
  }
  if (!isoDay.test(form.purchasedOn)) {
    return { error: "Informe a data da compra." };
  }
  if (form.purchasedOn > today) {
    return { error: "A data da compra não pode ser depois de hoje." };
  }
  return { input: { ...buyer, purchasedOn: form.purchasedOn, items } };
}

/** Total in cents and stamps in hundredths of the lines, ignoring unknown products and bad quantities. */
export function purchaseTotals(
  lines: { productId: string; quantity: string }[],
  products: ProductOption[],
): { total: number; stamps: number } {
  const byId = new Map(products.map((product) => [product.id, product]));
  return lines.reduce(
    (sum, line) => {
      const product = byId.get(line.productId);
      const quantity = wholeNumber.test(line.quantity) ? Number(line.quantity) : 0;
      if (!product) {
        return sum;
      }
      return { total: sum.total + product.price * quantity, stamps: sum.stamps + product.stampValue * quantity };
    },
    { total: 0, stamps: 0 },
  );
}

export const purchaseMessages: Record<PurchaseError, string> = {
  "customer-not-found": "Este cliente não existe mais. Busque de novo.",
  "product-unavailable": "Um dos produtos foi desativado. Remova-o e tente de novo.",
  "date-in-future": "A data da compra não pode ser depois de hoje.",
  cancelled: "Esta compra foi cancelada e não pode mais mudar.",
  "negative-balance": "O cliente já usou esses carimbos em um resgate, então a compra não pode mudar assim.",
  "not-found": "Esta compra não existe mais.",
  invalid: "Confira os produtos e as quantidades e tente de novo.",
  unavailable: "Não foi possível conectar à API. Tente de novo em instantes.",
};
