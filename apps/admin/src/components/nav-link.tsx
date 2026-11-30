"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

const baseClass = "flex min-h-11 items-center rounded-xl px-3 no-underline";
const currentClass = "bg-cream font-extrabold text-sidebar";
const otherClass = "font-bold text-cream hover:bg-cream/10";

function isCurrent(pathname: string, href: string): boolean {
  return href === "/" ? pathname === "/" : pathname === href || pathname.startsWith(`${href}/`);
}

export function NavLink({ href, children }: { href: string; children: string }) {
  const current = isCurrent(usePathname(), href);
  return (
    <Link
      href={href}
      aria-current={current ? "page" : undefined}
      className={`${baseClass} ${current ? currentClass : otherClass}`}
    >
      {children}
    </Link>
  );
}
