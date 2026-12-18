"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useOptimistic, useState, useTransition } from "react";

import type { SalesSummary } from "@/lib/insights-api";
import type { ProductionInsights } from "@/lib/production-api";
import { formatMonth, formatMonthName, shiftMonth } from "@/lib/months";
import { type Flavour, panelHref, toggleProduct, type Unit } from "@/lib/sales-panel";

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

function Arrow({ direction }: { direction: "previous" | "next" }) {
  return (
    <svg viewBox="0 0 24 24" className="size-5 fill-none stroke-current stroke-2" aria-hidden="true">
      <path d={direction === "previous" ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"} strokeLinecap="round" />
    </svg>
  );
}

type MonthPickerProps = { month: string; currentMonth: string; unit: Unit; chosen: string[] };

function MonthPicker({ month, currentMonth, unit, chosen }: MonthPickerProps) {
  return (
    <nav aria-label="Mês" className={pillClass}>
      <Link
        href={panelHref(shiftMonth(month, -1), unit, chosen)}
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
          href={panelHref(shiftMonth(month, 1), unit, chosen)}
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

const chipClass = "flex min-h-11 items-center gap-2 rounded-full border border-line px-4 font-bold";

type FlavourFilterProps = { options: Flavour[]; chosen: string[]; onChoose: (products: string[]) => void };

function FlavourFilter({ options, chosen, onChoose }: FlavourFilterProps) {
  const pressed = (on: boolean) => (on ? "border-accent bg-accent text-on-accent" : "bg-surface hover:bg-accent-soft");
  return (
    <div role="group" aria-label="Sabores" className="flex flex-wrap gap-2">
      <button
        type="button"
        aria-pressed={chosen.length === 0}
        onClick={() => onChoose([])}
        className={`${chipClass} ${pressed(chosen.length === 0)}`}
      >
        Todos
      </button>
      {options.map(({ productId, name, color }) => (
        <button
          key={productId}
          type="button"
          aria-pressed={chosen.includes(productId)}
          onClick={() => onChoose(toggleProduct(chosen, productId))}
          className={`${chipClass} ${pressed(chosen.includes(productId))}`}
        >
          <span className={`size-3 shrink-0 rounded-sm ${color}`} aria-hidden="true" />
          {name}
        </button>
      ))}
    </div>
  );
}

type SalesPanelProps = {
  summary: SalesSummary;
  ranking: SalesSummary;
  options: Flavour[];
  flavours: Flavour[];
  chosen: string[];
  production?: ProductionInsights;
  currentMonth: string;
  initialUnit: Unit;
};

/**
 * The unit switches in the browser, without a new request; the flavours ask the server again, since the stock can
 * only be counted there. Both stay in the URL for reloads and shared links.
 */
export function SalesPanel({
  summary,
  ranking,
  options,
  flavours,
  chosen,
  production,
  currentMonth,
  initialUnit,
}: SalesPanelProps) {
  const [unit, setUnit] = useState(initialUnit);
  const [filtering, startFiltering] = useTransition();
  const [choice, setChoice] = useOptimistic(chosen);
  const router = useRouter();

  function choose(next: Unit) {
    setUnit(next);
    window.history.replaceState(null, "", panelHref(summary.month, next, choice));
  }

  function filter(products: string[]) {
    startFiltering(() => {
      setChoice(products);
      router.push(panelHref(summary.month, unit, products), { scroll: false });
    });
  }

  const running = summary.month === currentMonth;
  const emptyTitle = chosen.length > 0 ? "Nenhuma venda destes sabores" : "Nenhuma venda";

  return (
    <>
      <div className="flex flex-wrap items-center gap-3">
        <MonthPicker month={summary.month} currentMonth={currentMonth} unit={unit} chosen={choice} />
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
      {options.length > 0 ? <FlavourFilter options={options} chosen={choice} onChoose={filter} /> : null}
      <div aria-busy={filtering} className={`flex flex-col gap-6 ${filtering ? "opacity-60" : ""}`}>
        {summary.days.length === 0 ? (
          <>
            <section className="rounded-card border border-line bg-surface p-6">
              <h2 className="font-display text-xl font-bold">
                {emptyTitle} em {formatMonthName(summary.month)}
              </h2>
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
              <FlavourRanking summary={ranking} flavours={options} chosen={chosen} unit={unit} />
              <WeekdayAverages summary={summary} unit={unit} />
            </div>
          </>
        )}
      </div>
    </>
  );
}
