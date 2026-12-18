import type { Metadata } from "next";
import { connection } from "next/server";
import { Suspense } from "react";

import { ApiStatus, ApiStatusFallback } from "@/components/api-status";
import { SalesPanel } from "@/components/sales-panel";
import { ApiUnavailableError } from "@/lib/admin-api";
import { getSalesSummary } from "@/lib/insights-api";
import { chooseMonth, monthOf } from "@/lib/months";
import { getProductionInsights } from "@/lib/production-api";
import { listProducts } from "@/lib/products-api";
import { chooseProducts, chooseUnit, flavoursOf } from "@/lib/sales-panel";

export const metadata: Metadata = { title: "Painel · keep·card" };

/** Production is extra: the sales still show when it fails to load. */
async function loadProduction(month: string, products: string[]) {
  try {
    return await getProductionInsights(month, products);
  } catch {
    return undefined;
  }
}

/**
 * With a filter the ranking still needs the whole month, its averages included, so it comes from a second summary
 * without the filter. The catalog loads first only when the URL names products, to drop ids it does not know.
 */
async function loadSales(month: string, requested: string | string[] | undefined) {
  try {
    const catalog = requested === undefined ? undefined : await listProducts();
    const chosen = chooseProducts(
      requested,
      (catalog ?? []).map(({ id }) => id),
    );
    const [summary, everything, products, production] = await Promise.all([
      getSalesSummary(month, chosen),
      chosen.length > 0 ? getSalesSummary(month) : undefined,
      catalog ?? listProducts(),
      loadProduction(month, chosen),
    ]);
    const ranking = everything ?? summary;
    const made = production?.days.flatMap((day) => day.made.map(({ productId }) => productId)) ?? [];
    const active = products.filter((product) => product.active).map(({ id }) => id);
    const options = flavoursOf(ranking, products, [...active, ...made, ...chosen]);
    const flavours =
      chosen.length > 0
        ? options.filter(({ productId }) => chosen.includes(productId))
        : flavoursOf(summary, products, made);
    return { summary, ranking, options, flavours, chosen, production };
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function Sales({ searchParams }: { searchParams: PageProps<"/insights">["searchParams"] }) {
  const { month, unit, products } = await searchParams;
  await connection();
  const currentMonth = monthOf(new Date());
  const sales = await loadSales(chooseMonth(month, currentMonth), products);
  if (sales) {
    return <SalesPanel {...sales} currentMonth={currentMonth} initialUnit={chooseUnit(unit)} />;
  }
  return (
    <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
      Não foi possível carregar as vendas. Tente de novo em instantes.
    </p>
  );
}

function SalesFallback() {
  return <div className="min-h-96 rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function InsightsPage({ searchParams }: PageProps<"/insights">) {
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-4xl font-bold">Painel</h1>
          <p className="text-ink-muted">Vendas da loja, mês a mês.</p>
        </div>
        <Suspense fallback={<ApiStatusFallback />}>
          <ApiStatus />
        </Suspense>
      </div>
      <Suspense fallback={<SalesFallback />}>
        <Sales searchParams={searchParams} />
      </Suspense>
    </>
  );
}
