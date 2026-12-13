import { formatPriceInput, formatStamps, parseHundredths, parseStamps } from "./format";
import type { Product, ProductInput } from "./products-api";

export type ProductFormValues = {
  name: string;
  price: string;
  stampValue: string;
  isReward: boolean;
  rewardCost: string;
  active: boolean;
};

export type ProductFormField = "name" | "price" | "stampValue" | "rewardCost";

export type FieldErrors = Partial<Record<ProductFormField, string>>;

export type ProductFormState = {
  values?: ProductFormValues;
  fieldErrors?: FieldErrors;
  error?: string;
};

const maxNameLength = 120;

export const emptyProduct: ProductFormValues = {
  name: "",
  price: "",
  stampValue: "",
  isReward: false,
  rewardCost: "",
  active: true,
};

export function toFormValues(product: Product): ProductFormValues {
  return {
    name: product.name,
    price: formatPriceInput(product.price),
    stampValue: formatStamps(product.stampValue),
    isReward: product.rewardCost !== null,
    rewardCost: product.rewardCost === null ? "" : formatStamps(product.rewardCost),
    active: product.active,
  };
}

export function readFormValues(formData: FormData): ProductFormValues {
  return {
    name: String(formData.get("name") ?? "").trim(),
    price: String(formData.get("price") ?? ""),
    stampValue: String(formData.get("stampValue") ?? ""),
    isReward: formData.get("isReward") === "on",
    rewardCost: String(formData.get("rewardCost") ?? ""),
    active: formData.get("active") === "on",
  };
}

export function validateProduct(values: ProductFormValues): { input?: ProductInput; fieldErrors: FieldErrors } {
  const fieldErrors: FieldErrors = {};
  if (!values.name) {
    fieldErrors.name = "Informe o nome.";
  } else if (values.name.length > maxNameLength) {
    fieldErrors.name = `Use até ${maxNameLength} caracteres.`;
  }
  const price = parseHundredths(values.price);
  if (price === undefined) {
    fieldErrors.price = "Informe o preço em reais, por exemplo 3,50.";
  }
  const stampValue = parseStamps(values.stampValue);
  if (stampValue === undefined) {
    fieldErrors.stampValue = "Informe um número inteiro de carimbos, por exemplo 1 ou 0.";
  }
  const rewardCost = values.isReward ? parseStamps(values.rewardCost) : null;
  if (values.isReward && !rewardCost) {
    fieldErrors.rewardCost = "Informe quantos carimbos o prêmio custa: um número inteiro, maior que zero.";
  }
  const hasErrors = Object.keys(fieldErrors).length > 0;
  if (hasErrors || price === undefined || stampValue === undefined || rewardCost === undefined) {
    return { fieldErrors };
  }
  return { input: { name: values.name, price, stampValue, rewardCost, active: values.active }, fieldErrors };
}
