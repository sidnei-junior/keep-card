import type { Metadata } from "next";
import { connection } from "next/server";
import { Suspense } from "react";

import { DayPicker } from "@/components/day-picker";
import { ProductionForm } from "@/components/production-form";
import { ProductionMonth } from "@/components/production-month";
import { ApiUnavailableError } from "@/lib/admin-api";
import { chooseMonth } from "@/lib/months";
import { chooseDay, formatDay, productionRows } from "@/lib/production";
import { getProduction } from "@/lib/production-api";
import { listProducts } from "@/lib/products-api";
import { todayInStore } from "@/lib/purchase-form";

export const metadata: Metadata = { title: "Produção · keep·card" };

async function load(day: string, month: string) {
  const dayMonth = day.slice(0, 7);
  try {
    const [products, ofDay, ofMonth] = await Promise.all([
      listProducts(),
      getProduction(dayMonth),
      month === dayMonth ? undefined : getProduction(month),
    ]);
    return { products, ofDay, ofMonth: ofMonth ?? ofDay };
  } catch (error) {
    if (error instanceof ApiUnavailableError) {
      return undefined;
    }
    throw error;
  }
}

async function Production({ searchParams }: { searchParams: PageProps<"/production">["searchParams"] }) {
  const { day: requestedDay, month: requestedMonth } = await searchParams;
  await connection();
  const today = todayInStore();
  const currentMonth = today.slice(0, 7);
  const day = chooseDay(requestedDay, today);
  const month = chooseMonth(typeof requestedMonth === "string" ? requestedMonth : day.slice(0, 7), currentMonth);
  const loaded = await load(day, month);
  if (!loaded) {
    return (
      <p role="alert" className="rounded-card border border-line bg-surface p-6 font-bold text-alert">
        Não foi possível carregar a produção. Tente de novo em instantes.
      </p>
    );
  }
  const recorded = loaded.ofDay.days.find((entry) => entry.day === day);
  return (
    <div className="grid items-start gap-6 xl:grid-cols-2">
      <section
        aria-labelledby="production-day"
        className="flex flex-col gap-4 rounded-card border border-line bg-surface p-6"
      >
        <div className="flex flex-col gap-3">
          <h2 id="production-day" className="font-display text-xl font-bold">
            Anotar produção · {formatDay(day)}
          </h2>
          <DayPicker day={day} today={today} />
        </div>
        <ProductionForm key={day} day={day} rows={productionRows(loaded.products, recorded)} />
      </section>
      <ProductionMonth production={loaded.ofMonth} day={day} currentMonth={currentMonth} />
    </div>
  );
}

function ProductionFallback() {
  return <div className="min-h-96 rounded-card border border-line bg-surface" aria-hidden="true" />;
}

export default function ProductionPage({ searchParams }: PageProps<"/production">) {
  return (
    <>
      <div className="flex flex-col gap-1">
        <h1 className="font-display text-4xl font-bold">Produção</h1>
        <p className="text-ink-muted">Quantos dindins de cada sabor foram feitos, dia a dia.</p>
      </div>
      <Suspense fallback={<ProductionFallback />}>
        <Production searchParams={searchParams} />
      </Suspense>
    </>
  );
}
