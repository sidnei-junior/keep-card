import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";

import { RegisterPurchaseForm } from "@/components/register-purchase-form";
import { ApiUnavailableError } from "@/lib/admin-api";
import { type ProductOption, todayInStore } from "@/lib/purchase-form";
import { listProducts } from "@/lib/products-api";

export const metadata: Metadata = { title: "Registrar compra · keep·card" };

async function loadProducts(): Promise<ProductOption[] | undefined> {
  try {
    return (await listProducts())
      .filter((product) => product.active)
      .map(({ id, name, price, stampValue }) => ({ id, name, price, stampValue }));
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function RegisterPurchase() {
  const products = await loadProducts();
  if (!products) {
    return (
      <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
        Não foi possível carregar os produtos. Tente de novo em instantes.
      </p>
    );
  }
  if (products.length === 0) {
    return (
      <section className="flex max-w-xl flex-col gap-3 rounded-card border border-line bg-surface p-6">
        <h2 className="font-display text-xl font-bold">Nenhum produto ativo</h2>
        <p className="text-ink-muted">Cadastre ou ative um produto antes de registrar compras.</p>
        <Link href="/products" className="font-bold text-accent hover:text-accent-strong">
          Ver produtos
        </Link>
      </section>
    );
  }
  return <RegisterPurchaseForm products={products} today={todayInStore()} />;
}

function RegisterPurchaseFallback() {
  return <div className="min-h-96 max-w-2xl rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function RegisterPurchasePage() {
  return (
    <>
      <div className="flex flex-col gap-1">
        <h1 className="font-display text-4xl font-bold">Registrar compra</h1>
        <p className="text-ink-muted">
          Os carimbos vão para o card aberto do cliente; se ele encher, um card novo é aberto.
        </p>
      </div>
      <Suspense fallback={<RegisterPurchaseFallback />}>
        <RegisterPurchase />
      </Suspense>
    </>
  );
}
