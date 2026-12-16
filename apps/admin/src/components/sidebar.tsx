import Link from "next/link";
import { type ReactNode, Suspense } from "react";

import { homePath } from "@/lib/routes";

import { NavLink, NavLinks, type NavSection } from "./nav-link";

const sections: NavSection[] = [
  { href: homePath, label: "Compras" },
  { href: "/insights", label: "Painel" },
  { href: "/production", label: "Produção" },
  { href: "/products", label: "Produtos" },
  { href: "/cards", label: "Cards" },
  { href: "/redemptions", label: "Resgates" },
];

export function Sidebar({ children }: { children?: ReactNode }) {
  return (
    <nav
      aria-label="Menu principal"
      className="flex w-full flex-col gap-1.5 bg-sidebar px-4.5 py-7 text-cream md:w-64 md:shrink-0"
    >
      <Link href={homePath} className="px-3 pb-6 font-display text-[26px] font-bold text-cream no-underline">
        keep·card
      </Link>
      <Suspense
        fallback={sections.map((section) => (
          <NavLink key={section.href} section={section} current={false} />
        ))}
      >
        <NavLinks sections={sections} />
      </Suspense>
      {children ? <div className="mt-auto pt-6">{children}</div> : null}
    </nav>
  );
}
