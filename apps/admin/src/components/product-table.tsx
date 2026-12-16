import Link from "next/link";

import { formatPrice, formatStampCount, formatStamps } from "@/lib/format";
import { colorNames, colorSwatches } from "@/lib/product-colors";
import type { Product } from "@/lib/products-api";

const headerClass = "px-4 py-3 text-left text-sm font-extrabold text-ink-muted";
const cellClass = "border-t border-line px-4 py-3";

export function ProductTable({ products }: { products: Product[] }) {
  if (products.length === 0) {
    return (
      <section className="rounded-card border border-line bg-surface p-6">
        <h2 className="font-display text-xl font-bold">Nenhum produto ainda</h2>
        <p className="mt-1 text-ink-muted">Cadastre o primeiro produto para lançar compras e prêmios.</p>
      </section>
    );
  }
  return (
    <div className="overflow-x-auto rounded-card border border-line bg-surface">
      <table className="w-full border-collapse">
        <thead>
          <tr>
            <th scope="col" className={headerClass}>
              Nome
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              Preço
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              Custo
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              Carimbos
            </th>
            <th scope="col" className={`${headerClass} text-right`}>
              Prêmio
            </th>
            <th scope="col" className={headerClass}>
              Status
            </th>
          </tr>
        </thead>
        <tbody>
          {products.map((product) => (
            <tr key={product.id} className={product.active ? undefined : "text-ink-muted"}>
              <th scope="row" className={`${cellClass} text-left font-bold`}>
                <span className="flex items-center gap-2">
                  <span
                    className={`size-3 shrink-0 rounded-full ${colorSwatches[product.color]}`}
                    title={colorNames[product.color]}
                    aria-hidden="true"
                  />
                  <Link href={`/products/${product.id}`} className="text-accent hover:text-accent-strong">
                    {product.name}
                  </Link>
                </span>
              </th>
              <td className={`${cellClass} text-right tabular-nums`}>{formatPrice(product.price)}</td>
              <td className={`${cellClass} text-right tabular-nums`}>{formatPrice(product.productionCost)}</td>
              <td className={`${cellClass} text-right tabular-nums`}>{formatStamps(product.stampValue)}</td>
              <td className={`${cellClass} text-right tabular-nums`}>
                {product.rewardCost === null ? "—" : formatStampCount(product.rewardCost)}
              </td>
              <td className={cellClass}>
                <span
                  className={`inline-flex rounded-full px-3 py-1 text-sm font-bold ${
                    product.active ? "bg-accent-soft text-ink" : "border border-line text-ink-muted"
                  }`}
                >
                  {product.active ? "Ativo" : "Inativo"}
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
