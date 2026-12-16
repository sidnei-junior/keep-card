import type { Metadata } from "next";
import { Suspense } from "react";

import { ProductForm } from "@/components/product-form";
import { nextColor } from "@/lib/product-colors";
import { emptyProduct } from "@/lib/product-form";
import { listProducts } from "@/lib/products-api";

export const metadata: Metadata = { title: "Novo produto · keep·card" };

async function NewProduct() {
  const products = await listProducts();
  const color = nextColor(products.map((product) => product.color));
  return <ProductForm initialValues={{ ...emptyProduct, color }} />;
}

function NewProductFallback() {
  return <div className="min-h-96 max-w-xl rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function NewProductPage() {
  return (
    <>
      <h1 className="font-display text-4xl font-bold">Novo produto</h1>
      <Suspense fallback={<NewProductFallback />}>
        <NewProduct />
      </Suspense>
    </>
  );
}
