import type { Metadata } from "next";
import { Suspense } from "react";

import { ApiStatus, ApiStatusFallback } from "@/components/api-status";

export const metadata: Metadata = { title: "Painel · keep·card" };

export default function InsightsPage() {
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-4xl font-bold">Painel</h1>
          <p className="text-ink-muted">Produtos, cards, compras e prêmios da loja.</p>
        </div>
        <Suspense fallback={<ApiStatusFallback />}>
          <ApiStatus />
        </Suspense>
      </div>
      <section className="rounded-card border border-line bg-surface p-6">
        <h2 className="font-display text-xl font-bold">Em construção</h2>
        <p className="mt-1 text-ink-muted">Os indicadores de recorrência dos clientes chegam no próximo milestone.</p>
      </section>
    </>
  );
}
