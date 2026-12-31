import Link from "next/link";

const stepClass = "inline-flex min-h-11 items-center rounded-full px-4 font-bold no-underline";

function Step({ label, href }: { label: string; href: string | undefined }) {
  if (href === undefined) {
    return <span className={`${stepClass} text-ink-muted opacity-50`}>{label}</span>;
  }
  return (
    <Link href={href} className={`${stepClass} text-ink hover:bg-accent-soft`}>
      {label}
    </Link>
  );
}

type PageNavProps = { label: string; page: number; pages: number; hrefOf: (page: number) => string };

/** Moves through the pages of a list; a list that fits in one page needs no navigation. */
export function PageNav({ label, page, pages, hrefOf }: PageNavProps) {
  if (pages <= 1) {
    return null;
  }
  return (
    <nav
      aria-label={label}
      className="flex w-fit flex-wrap items-center gap-1 self-center rounded-full border border-line bg-surface p-1"
    >
      <Step label="Anterior" href={page > 1 ? hrefOf(page - 1) : undefined} />
      <span className="px-2 font-extrabold tabular-nums">
        Página {page} de {pages}
      </span>
      <Step label="Próxima" href={page < pages ? hrefOf(page + 1) : undefined} />
    </nav>
  );
}
