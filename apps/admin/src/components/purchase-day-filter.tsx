"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useId, useState } from "react";

import type { PaymentFilter } from "@/lib/payment-filter";
import { choosePurchaseDay, firstPurchaseDay, purchasesHref } from "@/lib/purchase-list";

type PurchaseDayFilterProps = { payment: PaymentFilter; day: string; today: string };

/**
 * Shows the purchases of one day as soon as it is picked, keeping the payment filter. The field keeps its own value so
 * a day can be typed digit by digit while the list follows.
 */
export function PurchaseDayFilter({ payment, day, today }: PurchaseDayFilterProps) {
  const router = useRouter();
  const inputId = useId();
  const [typed, setTyped] = useState(day);
  const [shownDay, setShownDay] = useState(day);
  if (shownDay !== day) {
    setShownDay(day);
    setTyped(day);
  }
  return (
    <div className="flex flex-wrap items-center gap-3">
      <label htmlFor={inputId} className="font-bold">
        Dia
      </label>
      <input
        id={inputId}
        type="date"
        value={typed}
        min={firstPurchaseDay}
        max={today}
        onChange={(event) => {
          const chosen = event.target.value;
          setTyped(chosen);
          if (chosen === "" || choosePurchaseDay(chosen, today) !== "") {
            router.push(purchasesHref({ payment, day: chosen }), { scroll: false });
          }
        }}
        className="min-h-11 w-fit rounded-xl border border-line bg-surface px-3"
      />
      {day !== "" && (
        <Link
          href={purchasesHref({ payment })}
          scroll={false}
          className="inline-flex min-h-11 items-center rounded-full px-4 font-bold text-accent no-underline hover:bg-accent-soft"
        >
          Limpar dia
        </Link>
      )}
    </div>
  );
}
