"use client";

import Link from "next/link";
import { useState } from "react";

import type { SalesSummary } from "@/lib/insights-api";
import type { ProductionInsights } from "@/lib/production-api";
import { formatMonth, formatMonthName, shiftMonth } from "@/lib/months";
import type { Flavour, Unit } from "@/lib/sales-panel";

import { FlavourRanking } from "./flavour-ranking";
import { ProductionTotals } from "./production-totals";
import { SalesChart } from "./sales-chart";
import { SalesTotals } from "./sales-totals";
import { WeekdayAverages } from "./weekday-averages";

const units: { unit: Unit; label: string }[] = [
  { unit: "quantity", label: "Quantidade" },
  { unit: "revenue", label: "R$" },
];
const pillClass = "flex items-center rounded-full border border-line bg-surface p-1";
const arrowClass = "flex size-11 items-center justify-center rounded-full text-ink";

function panelHref(month: string, unit: Unit): string {
  return `/insights?${new URLSearchParams({ month, unit })}`;
}

function Arrow({ direction }: { direction: "previous" | "next" }) {
  return (
    <svg viewBox="0 0 24 24" className="size-5 fill-none stroke-current stroke-2" aria-hidden="true">
      <path d={direction === "previous" ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"} strokeLinecap="round" />
    </svg>
  );
}

function MonthPicker({ month, currentMonth, unit }: { month: string; currentMonth: string; unit: Unit }) {
  return (
    <nav aria-label="Mês" className={pillClass}>
      <Link
        href={panelHref(shiftMonth(month, -1), unit)}
        scroll={false}
        aria-label="Mês anterior"
        className={`${arrowClass} hover:bg-accent-soft`}
      >
        <Arrow direction="previous" />
      </Link>
      <span aria-live="polite" className="min-w-36 text-center font-extrabold">
        {formatMonth(month)}
      </span>
      {month < currentMonth ? (
        <Link
          href={panelHref(shiftMonth(month, 1), unit)}
          scroll={false}
          aria-label="Próximo mês"
          className={`${arrowClass} hover:bg-accent-soft`}
        >
          <Arrow direction="next" />
        </Link>
      ) : (
        <span className={`${arrowClass} opacity-35`}>
          <Arrow direction="next" />
        </span>
      )}
    </nav>
  );
}

type SalesPanelProps = {
  summary: SalesSummary;
  flavours: Flavour[];
  production?: ProductionInsights;
  currentMonth: string;
  initialUnit: Unit;
};

/** The unit switches in the browser, without a new request, and stays in the URL for reloads and shared links. */
export function SalesPanel({ summary, flavours, production, currentMonth, initialUnit }: SalesPanelProps) {
  const [unit, setUnit] = useState(initialUnit);

  function choose(next: Unit) {
    setUnit(next);
    window.history.replaceState(null, "", panelHref(summary.month, next));
  }

  const running = summary.month === currentMonth;

  return (
    <>
      <div className="flex flex-wrap items-center gap-3">
        <MonthPicker month={summary.month} currentMonth={currentMonth} unit={unit} />
        <div role="group" aria-label="Mostrar em" className={pillClass}>
          {units.map((option) => (
            <button
              key={option.unit}
              type="button"
              aria-pressed={option.unit === unit}
              onClick={() => choose(option.unit)}
              className={`min-h-11 min-w-11 rounded-full px-4 font-bold ${
                option.unit === unit ? "bg-accent text-on-accent" : "hover:bg-accent-soft"
              }`}
            >
              {option.label}
            </button>
          ))}
        </div>
      </div>
      {summary.days.length === 0 ? (
        <>
          <section className="rounded-card border border-line bg-surface p-6">
            <h2 className="font-display text-xl font-bold">Nenhuma venda em {formatMonthName(summary.month)}</h2>
            <p className="mt-1 text-ink-muted">As compras registradas neste mês aparecem aqui.</p>
          </section>
          {production && production.batches > 0 ? (
            <ProductionTotals summary={summary} production={production} running={running} />
          ) : null}
        </>
      ) : (
        <>
          <div className="flex flex-col gap-4">
            <SalesTotals summary={summary} />
            {production ? <ProductionTotals summary={summary} production={production} running={running} /> : null}
          </div>
          <SalesChart summary={summary} flavours={flavours} production={production} unit={unit} />
          <div className="grid gap-6 xl:grid-cols-[3fr_2fr]">
            <FlavourRanking summary={summary} flavours={flavours} unit={unit} />
            <WeekdayAverages summary={summary} unit={unit} />
          </div>
        </>
      )}
    </>
  );
}
