import { formatPriceInput, formatStamps, parseHundredths, parseStamps } from "./format";
import { isProductColor, type ProductColor } from "./product-colors";
import type { Product, ProductInput } from "./products-api";

export type ProductFormValues = {
  name: string;
  price: string;
  stampValue: string;
  isReward: boolean;
  rewardCost: string;
  active: boolean;
  color: ProductColor;
  productionCost: string;
};

export type ProductFormField = "name" | "price" | "productionCost" | "stampValue" | "rewardCost" | "color";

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
  color: "PINK",
  productionCost: "",
};

export function toFormValues(product: Product): ProductFormValues {
  return {
    name: product.name,
    price: formatPriceInput(product.price),
    stampValue: formatStamps(product.stampValue),
    isReward: product.rewardCost !== null,
    rewardCost: product.rewardCost === null ? "" : formatStamps(product.rewardCost),
    active: product.active,
    color: product.color,
    productionCost: formatPriceInput(product.productionCost),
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
    color: String(formData.get("color") ?? "") as ProductColor,
    productionCost: String(formData.get("productionCost") ?? ""),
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
  const productionCost = parseHundredths(values.productionCost);
  if (productionCost === undefined) {
    fieldErrors.productionCost = "Informe quanto custa fazer uma unidade, por exemplo 1,80.";
  }
  if (!isProductColor(values.color)) {
    fieldErrors.color = "Escolha uma cor.";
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
  if (
    hasErrors ||
    price === undefined ||
    productionCost === undefined ||
    stampValue === undefined ||
    rewardCost === undefined
  ) {
    return { fieldErrors };
  }
  const { name, active, color } = values;
  return { input: { name, price, stampValue, rewardCost, active, color, productionCost }, fieldErrors };
}
