import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";

import { EditPurchaseForm } from "@/components/edit-purchase-form";
import { PaymentCheck } from "@/components/payment-check";
import { PurchaseTable } from "@/components/purchase-table";
import { ApiUnavailableError } from "@/lib/admin-api";
import { formatDay } from "@/lib/format";
import { todayInStore } from "@/lib/purchase-form";
import { listProducts } from "@/lib/products-api";
import { getPurchase } from "@/lib/purchases-api";

export const metadata: Metadata = { title: "Compra · keep·card" };

async function load(id: string) {
  try {
    const [purchase, products] = await Promise.all([getPurchase(id), listProducts()]);
    return { purchase, products: products.filter((product) => product.active) };
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function EditPurchase({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const loaded = await load(id);
  if (!loaded) {
    return (
      <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
        Não foi possível carregar a compra. Tente de novo em instantes.
      </p>
    );
  }
  const { purchase, products } = loaded;
  if (!purchase) {
    notFound();
  }
  return (
    <>
      <h1 className="font-display text-4xl font-bold">Compra de {formatDay(purchase.purchasedOn)}</h1>
      {purchase.status === "CANCELLED" ? (
        <>
          <p className="font-bold">Esta compra foi cancelada e não pode mais mudar.</p>
          <PurchaseTable purchases={[purchase]} />
          <Link href="/purchases" className="font-bold text-accent hover:text-accent-strong">
            Ver compras
          </Link>
        </>
      ) : (
        <>
          <PaymentCheck purchase={purchase} />
          <EditPurchaseForm
            purchase={purchase}
            products={products.map(({ id: productId, name, price, stampValue }) => ({
              id: productId,
              name,
              price,
              stampValue,
            }))}
            today={todayInStore()}
          />
        </>
      )}
    </>
  );
}

function EditPurchaseFallback() {
  return <div className="min-h-96 max-w-2xl rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function EditPurchasePage(props: PageProps<"/purchases/[id]">) {
  return (
    <Suspense fallback={<EditPurchaseFallback />}>
      <EditPurchase params={props.params} />
    </Suspense>
  );
}
