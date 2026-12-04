import Link from "next/link";

export default function CardNotFound() {
  return (
    <section className="flex max-w-xl flex-col gap-3 rounded-card border border-line bg-surface p-6">
      <h1 className="font-display text-2xl font-bold">Card não encontrado</h1>
      <p className="text-ink-muted">O link pode estar errado. Volte para a lista e escolha o card de novo.</p>
      <Link href="/cards" className="font-bold text-accent hover:text-accent-strong">
        Ver cards
      </Link>
    </section>
  );
}
