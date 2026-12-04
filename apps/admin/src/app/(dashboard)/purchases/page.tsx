import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";

import { PurchaseTable } from "@/components/purchase-table";
import { ApiUnavailableError } from "@/lib/admin-api";
import { listPurchases, type Purchase } from "@/lib/purchases-api";

export const metadata: Metadata = { title: "Compras · keep·card" };

async function loadPurchases(): Promise<Purchase[] | undefined> {
  try {
    return await listPurchases();
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function PurchaseList() {
  const purchases = await loadPurchases();
  if (purchases) {
    return <PurchaseTable purchases={purchases} />;
  }
  return (
    <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
      Não foi possível carregar as compras. Tente de novo em instantes.
    </p>
  );
}

function PurchaseListFallback() {
  return <div className="min-h-48 rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function PurchasesPage() {
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-4xl font-bold">Compras</h1>
          <p className="text-ink-muted">
            As 50 compras mais recentes. Cada compra rende carimbos para o card do cliente.
          </p>
        </div>
        <Link
          href="/purchases/new"
          className="inline-flex min-h-12 items-center rounded-full bg-accent px-6 font-extrabold text-on-accent no-underline hover:bg-accent-strong"
        >
          Registrar compra
        </Link>
      </div>
      <Suspense fallback={<PurchaseListFallback />}>
        <PurchaseList />
      </Suspense>
    </>
  );
}
