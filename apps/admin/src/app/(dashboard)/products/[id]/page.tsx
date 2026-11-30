import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";

import { ProductForm } from "@/components/product-form";
import { toFormValues } from "@/lib/product-form";
import { getProduct } from "@/lib/products-api";

export const metadata: Metadata = { title: "Editar produto · keep·card" };

async function EditProduct({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const product = await getProduct(id);
  if (!product) {
    notFound();
  }
  return (
    <>
      <h1 className="font-display text-4xl font-bold">{product.name}</h1>
      <ProductForm key={product.id} id={product.id} initialValues={toFormValues(product)} />
    </>
  );
}

function EditProductFallback() {
  return <div className="min-h-96 max-w-xl rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function EditProductPage(props: PageProps<"/products/[id]">) {
  return (
    <Suspense fallback={<EditProductFallback />}>
      <EditProduct params={props.params} />
    </Suspense>
  );
}
