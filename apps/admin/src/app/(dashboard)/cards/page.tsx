import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";

import { CardTable } from "@/components/card-table";
import { ApiUnavailableError } from "@/lib/admin-api";
import { type Card, listCards } from "@/lib/cards-api";

export const metadata: Metadata = { title: "Cards · keep·card" };

async function loadCards(): Promise<Card[] | undefined> {
  try {
    return await listCards();
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function CardList() {
  const cards = await loadCards();
  if (cards) {
    return <CardTable cards={cards} />;
  }
  return (
    <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
      Não foi possível carregar os cards. Tente de novo em instantes.
    </p>
  );
}

function CardListFallback() {
  return <div className="min-h-48 rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function CardsPage() {
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-4xl font-bold">Cards</h1>
          <p className="text-ink-muted">
            Cada card tem um número sequencial e pertence a um cliente, com ou sem conta.
          </p>
        </div>
        <Link
          href="/cards/new"
          className="inline-flex min-h-12 items-center rounded-full bg-accent px-6 font-extrabold text-on-accent no-underline hover:bg-accent-strong"
        >
          Emitir card
        </Link>
      </div>
      <Suspense fallback={<CardListFallback />}>
        <CardList />
      </Suspense>
    </>
  );
}
