import Link from "next/link";

import { type PaymentFilter, paymentFilterHref, paymentFilters } from "@/lib/payment-filter";

export function PaymentFilterNav({ chosen }: { chosen: PaymentFilter }) {
  return (
    <nav
      aria-label="Filtrar por pagamento"
      className="flex w-fit flex-wrap gap-1 rounded-full border border-line bg-surface p-1"
    >
      {paymentFilters.map(({ filter, label }) => (
        <Link
          key={filter}
          href={paymentFilterHref(filter)}
          aria-current={filter === chosen ? "page" : undefined}
          className={`inline-flex min-h-11 items-center rounded-full px-4 font-bold no-underline ${
            filter === chosen ? "bg-accent text-on-accent" : "text-ink hover:bg-accent-soft"
          }`}
        >
          {label}
        </Link>
      ))}
    </nav>
  );
}
