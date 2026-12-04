import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";

import { RedemptionTable } from "@/components/redemption-table";
import { ApiUnavailableError } from "@/lib/admin-api";
import { listRedemptions, type Redemption } from "@/lib/redemptions-api";

export const metadata: Metadata = { title: "Resgates · keep·card" };

async function loadRedemptions(): Promise<Redemption[] | undefined> {
  try {
    return await listRedemptions();
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function RedemptionList() {
  const redemptions = await loadRedemptions();
  if (redemptions) {
    return <RedemptionTable redemptions={redemptions} />;
  }
  return (
    <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
      Não foi possível carregar os resgates. Tente de novo em instantes.
    </p>
  );
}

function RedemptionListFallback() {
  return <div className="min-h-48 rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function RedemptionsPage() {
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-4xl font-bold">Resgates</h1>
          <p className="text-ink-muted">
            Os 50 resgates mais recentes. Cancelar um resgate devolve os carimbos ao cliente.
          </p>
        </div>
        <Link
          href="/redemptions/new"
          className="inline-flex min-h-12 items-center rounded-full bg-accent px-6 font-extrabold text-on-accent no-underline hover:bg-accent-strong"
        >
          Resgatar prêmio
        </Link>
      </div>
      <Suspense fallback={<RedemptionListFallback />}>
        <RedemptionList />
      </Suspense>
    </>
  );
}
