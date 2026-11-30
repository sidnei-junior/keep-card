"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";

import { type ProductFormState, readFormValues, validateProduct } from "@/lib/product-form";
import { type SaveError, saveProduct } from "@/lib/products-api";

const productsPath = "/products";

const saveMessages: Record<Exclude<SaveError, "name-taken">, string> = {
  invalid: "Confira os campos e tente de novo.",
  "not-found": "Este produto não existe mais.",
  unavailable: "Não foi possível conectar à API. Tente de novo em instantes.",
};

export async function saveProductAction(_previous: ProductFormState, formData: FormData): Promise<ProductFormState> {
  const values = readFormValues(formData);
  const { input, fieldErrors } = validateProduct(values);
  if (!input) {
    return { values, fieldErrors };
  }

  const id = String(formData.get("id") ?? "") || undefined;
  const result = await saveProduct(input, id);
  if (!result.ok) {
    if (result.error === "name-taken") {
      return { values, fieldErrors: { name: "Já existe um produto com este nome." } };
    }
    return { values, error: saveMessages[result.error] };
  }

  revalidatePath(productsPath);
  redirect(productsPath);
}
