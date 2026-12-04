"use client";

import { useEffect, useState } from "react";

import { findCustomers } from "@/app/(dashboard)/cards/actions";
import type { CardOwner } from "@/lib/cards-api";
import { formatPhone } from "@/lib/format";

const searchDelayMs = 250;
const minQueryLength = 2;

export const inputClass = "min-h-11 rounded-xl border border-line bg-surface px-3 font-normal";
export const primaryButtonClass =
  "min-h-12 rounded-full bg-accent px-6 font-extrabold text-on-accent hover:bg-accent-strong disabled:opacity-60";
export const secondaryButtonClass =
  "inline-flex min-h-12 items-center rounded-full border border-line px-6 font-bold text-ink no-underline hover:bg-surface";

export function ownerDetail(owner: CardOwner): string {
  const account = owner.anonymous ? "sem conta" : (owner.email ?? "com conta");
  return owner.phone ? `${account} · ${formatPhone(owner.phone)}` : account;
}

/** Debounced customer search by name, email or phone; results for an older query are never shown. */
export function useCustomerSearch(query: string, enabled: boolean): CardOwner[] {
  const [results, setResults] = useState<{ query: string; customers: CardOwner[] }>({ query: "", customers: [] });
  useEffect(() => {
    if (!enabled || query.trim().length < minQueryLength) {
      return;
    }
    let current = true;
    const timer = setTimeout(async () => {
      const customers = await findCustomers(query);
      if (current) {
        setResults({ query, customers });
      }
    }, searchDelayMs);
    return () => {
      current = false;
      clearTimeout(timer);
    };
  }, [query, enabled]);
  return enabled && results.query === query ? results.customers : [];
}
