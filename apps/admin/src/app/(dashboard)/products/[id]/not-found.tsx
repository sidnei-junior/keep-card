import Link from "next/link";

export default function ProductNotFound() {
  return (
    <section className="flex max-w-xl flex-col gap-3 rounded-card border border-line bg-surface p-6">
      <h1 className="font-display text-2xl font-bold">Produto não encontrado</h1>
      <p className="text-ink-muted">O link pode estar errado. Volte para a lista e escolha o produto de novo.</p>
      <Link href="/products" className="font-bold text-accent hover:text-accent-strong">
        Ver produtos
      </Link>
    </section>
  );
}
