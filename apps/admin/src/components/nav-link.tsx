"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

export type NavSection = { href: string; label: string };

const baseClass = "flex min-h-11 items-center rounded-xl px-3 no-underline";
const currentClass = "bg-cream font-extrabold text-sidebar";
const otherClass = "font-bold text-cream hover:bg-cream/10";

function isCurrent(pathname: string, href: string): boolean {
  return href === "/" ? pathname === "/" : pathname === href || pathname.startsWith(`${href}/`);
}

export function NavLink({ section, current }: { section: NavSection; current: boolean }) {
  return (
    <Link
      href={section.href}
      aria-current={current ? "page" : undefined}
      className={`${baseClass} ${current ? currentClass : otherClass}`}
    >
      {section.label}
    </Link>
  );
}

/** Reads the URL, so it must render inside `<Suspense>` on dynamic routes such as `/products/[id]`. */
export function NavLinks({ sections }: { sections: NavSection[] }) {
  const pathname = usePathname();
  return sections.map((section) => (
    <NavLink key={section.href} section={section} current={isCurrent(pathname, section.href)} />
  ));
}
