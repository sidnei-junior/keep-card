import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";

import { LinkAccountForm } from "@/components/link-account-form";
import { ApiUnavailableError } from "@/lib/admin-api";
import { type Card, listCards } from "@/lib/cards-api";
import { formatCardNumber } from "@/lib/format";

export const metadata: Metadata = { title: "Vincular conta · keep·card" };

async function findCard(id: string): Promise<Card | undefined | "unavailable"> {
  try {
    return (await listCards()).find((card) => card.id === id);
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return "unavailable";
    }
    throw error;
  }
}

async function LinkAccount({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const card = await findCard(id);
  if (card === "unavailable") {
    return (
      <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
        Não foi possível carregar o card. Tente de novo em instantes.
      </p>
    );
  }
  if (!card) {
    notFound();
  }
  const { customer } = card;
  return (
    <>
      <div className="flex flex-col gap-1">
        <h1 className="font-display text-4xl font-bold">Vincular conta</h1>
        <p className="text-ink-muted">
          Card {formatCardNumber(card.number)} de <strong className="text-ink">{customer.name}</strong>.
        </p>
      </div>
      {customer.anonymous ? (
        <LinkAccountForm customer={customer} />
      ) : (
        <section className="flex max-w-xl flex-col gap-3 rounded-card border border-line bg-surface p-6">
          <p>
            {customer.name} já tem conta ({customer.email}). O vínculo é definitivo e não pode ser trocado.
          </p>
          <Link href="/cards" className="font-bold text-accent hover:text-accent-strong">
            Ver cards
          </Link>
        </section>
      )}
    </>
  );
}

function LinkAccountFallback() {
  return <div className="min-h-64 max-w-xl rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function LinkAccountPage(props: PageProps<"/cards/[id]/link">) {
  return (
    <Suspense fallback={<LinkAccountFallback />}>
      <LinkAccount params={props.params} />
    </Suspense>
  );
}
