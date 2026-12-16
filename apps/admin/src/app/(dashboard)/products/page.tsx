import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";

import { ProductTable } from "@/components/product-table";
import { ApiUnavailableError } from "@/lib/admin-api";
import { listProducts, type Product } from "@/lib/products-api";

export const metadata: Metadata = { title: "Produtos · keep·card" };

async function loadProducts(): Promise<Product[] | undefined> {
  try {
    return await listProducts();
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function ProductList() {
  const products = await loadProducts();
  if (products) {
    return <ProductTable products={products} />;
  }
  return (
    <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
      Não foi possível carregar os produtos. Tente de novo em instantes.
    </p>
  );
}

function ProductListFallback() {
  return <div className="min-h-48 rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function ProductsPage() {
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-4xl font-bold">Produtos</h1>
          <p className="text-ink-muted">
            Preço, custo, cor, carimbos por unidade e quais produtos podem ser resgatados como prêmio.
          </p>
        </div>
        <Link
          href="/products/new"
          className="inline-flex min-h-12 items-center rounded-full bg-accent px-6 font-extrabold text-on-accent no-underline hover:bg-accent-strong"
        >
          Novo produto
        </Link>
      </div>
      <Suspense fallback={<ProductListFallback />}>
        <ProductList />
      </Suspense>
    </>
  );
}
