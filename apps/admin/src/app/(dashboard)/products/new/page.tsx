import type { Metadata } from "next";

import { ProductForm } from "@/components/product-form";
import { emptyProduct } from "@/lib/product-form";

export const metadata: Metadata = { title: "Novo produto · keep·card" };

export default function NewProductPage() {
  return (
    <>
      <h1 className="font-display text-4xl font-bold">Novo produto</h1>
      <ProductForm initialValues={emptyProduct} />
    </>
  );
}
