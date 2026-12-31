import type { Metadata } from "next";
import Link from "next/link";
import { redirect } from "next/navigation";
import { connection } from "next/server";
import { Suspense } from "react";

import { PageNav } from "@/components/page-nav";
import { PaymentFilterNav } from "@/components/payment-filter-nav";
import { PurchaseDayFilter } from "@/components/purchase-day-filter";
import { type EmptyPurchases, PurchaseTable } from "@/components/purchase-table";
import { ApiUnavailableError } from "@/lib/admin-api";
import { formatDay } from "@/lib/format";
import { choosePaymentFilter, type PaymentFilter, paymentStatusOf } from "@/lib/payment-filter";
import { todayInStore } from "@/lib/purchase-form";
import {
  choosePage,
  choosePurchaseDay,
  pageCount,
  type PurchaseListView,
  purchasesHref,
  purchasesPerPage,
} from "@/lib/purchase-list";
import { listPurchases, type PurchasePage } from "@/lib/purchases-api";

export const metadata: Metadata = { title: "Compras · keep·card" };

const views: Record<PaymentFilter, { description: string; empty?: EmptyPurchases }> = {
  all: {
    description: "Todas as compras, das mais novas às mais antigas. Cada compra rende carimbos para o card do cliente.",
  },
  paid: {
    description: "As compras pagas, das mais novas às mais antigas, sem as canceladas.",
    empty: { title: "Nenhuma compra paga", detail: "Marque uma compra como paga quando o dinheiro dela entrar." },
  },
  unchecked: {
    description: "Todas as compras que ainda não foram marcadas como pagas, das mais novas às mais antigas.",
    empty: { title: "Nenhuma compra para conferir", detail: "Todas as compras ativas já foram marcadas como pagas." },
  },
};

const noneOnDay: Record<PaymentFilter, string> = {
  all: "Nenhuma compra",
  paid: "Nenhuma compra paga",
  unchecked: "Nenhuma compra para conferir",
};

function emptyView({ payment, day }: PurchaseListView): EmptyPurchases | undefined {
  return day === ""
    ? views[payment].empty
    : { title: `${noneOnDay[payment]} em ${formatDay(day)}`, detail: "Escolha outro dia ou limpe o filtro." };
}

async function loadPurchases({ payment, day, page }: PurchaseListView): Promise<PurchasePage | undefined> {
  try {
    return await listPurchases({ page, size: purchasesPerPage, payment: paymentStatusOf(payment), day });
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function PurchaseList({ view }: { view: PurchaseListView }) {
  const found = await loadPurchases(view);
  if (!found) {
    return (
      <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
        Não foi possível carregar as compras. Tente de novo em instantes.
      </p>
    );
  }
  const pages = pageCount(found.total);
  if (view.page > pages) {
    redirect(purchasesHref({ ...view, page: pages }));
  }
  return (
    <>
      <PurchaseTable purchases={found.purchases} empty={emptyView(view)} />
      <PageNav
        label="Páginas de compras"
        page={view.page}
        pages={pages}
        hrefOf={(page) => purchasesHref({ ...view, page })}
      />
    </>
  );
}

function PurchaseListFallback() {
  return <div className="min-h-48 rounded-card border border-line bg-surface" aria-hidden="true" />;
}

async function Purchases({ searchParams }: { searchParams: PageProps<"/purchases">["searchParams"] }) {
  const { payment, day, page } = await searchParams;
  await connection();
  const today = todayInStore();
  const view: PurchaseListView = {
    payment: choosePaymentFilter(payment),
    day: choosePurchaseDay(day, today),
    page: choosePage(page),
  };
  return (
    <>
      <p className="text-ink-muted">{views[view.payment].description}</p>
      <div className="flex flex-wrap items-center gap-4">
        <PaymentFilterNav chosen={view.payment} day={view.day} />
        <PurchaseDayFilter payment={view.payment} day={view.day} today={today} />
      </div>
      <Suspense key={purchasesHref(view)} fallback={<PurchaseListFallback />}>
        <PurchaseList view={view} />
      </Suspense>
    </>
  );
}

export default function PurchasesPage({ searchParams }: PageProps<"/purchases">) {
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="font-display text-4xl font-bold">Compras</h1>
        <Link
          href="/purchases/new"
          className="inline-flex min-h-12 items-center rounded-full bg-accent px-6 font-extrabold text-on-accent no-underline hover:bg-accent-strong"
        >
          Registrar compra
        </Link>
      </div>
      <Suspense fallback={<PurchaseListFallback />}>
        <Purchases searchParams={searchParams} />
      </Suspense>
    </>
  );
}
