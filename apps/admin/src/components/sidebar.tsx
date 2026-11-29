import Link from "next/link";
import type { ReactNode } from "react";

const upcomingSections = ["Produtos", "Estoque", "Cards", "Compras", "Prêmios"];

export function Sidebar({ children }: { children?: ReactNode }) {
  return (
    <nav
      aria-label="Menu principal"
      className="flex w-full flex-col gap-1.5 bg-sidebar px-4.5 py-7 text-cream md:w-64 md:shrink-0"
    >
      <Link href="/" className="px-3 pb-6 font-display text-[26px] font-bold text-cream no-underline">
        keep·card
      </Link>
      <Link
        href="/"
        aria-current="page"
        className="flex min-h-11 items-center rounded-xl bg-cream px-3 font-extrabold text-sidebar no-underline"
      >
        Painel
      </Link>
      {upcomingSections.map((section) => (
        <span
          key={section}
          aria-disabled="true"
          className="flex min-h-11 items-center justify-between rounded-xl px-3 font-bold text-cream/80"
        >
          {section}
          <span className="text-xs font-semibold text-cream/80">em breve</span>
        </span>
      ))}
      {children ? <div className="mt-auto pt-6">{children}</div> : null}
    </nav>
  );
}
