"use client";

import { useId, useState } from "react";

import { formatPrice, formatStamps } from "@/lib/format";
import { maxLines, maxQuantity, type ProductOption, purchaseTotals } from "@/lib/purchase-form";

import { inputClass } from "./customer-search";

export type LineValue = { key: number; productId: string; quantity: string };

let nextKey = 0;

export function newLine(productId = "", quantity = "1"): LineValue {
  nextKey += 1;
  return { key: nextKey, productId, quantity };
}

export function useLines(initial?: LineValue[]) {
  return useState<LineValue[]>(() => initial ?? [newLine()]);
}

function stampsLabel(hundredths: number): string {
  return hundredths === 100 ? "1 carimbo" : `${formatStamps(hundredths)} carimbos`;
}

/** Product and quantity rows of a purchase with live totals; submits `productId` and `quantity` pairs in order. */
export function PurchaseLines({
  products,
  lines,
  onChange,
}: {
  products: ProductOption[];
  lines: LineValue[];
  onChange: (lines: LineValue[]) => void;
}) {
  const baseId = useId();
  const totals = purchaseTotals(lines, products);
  const update = (key: number, change: Partial<LineValue>) =>
    onChange(lines.map((line) => (line.key === key ? { ...line, ...change } : line)));

  return (
    <fieldset className="flex flex-col gap-3">
      <legend className="mb-1.5 font-bold">Produtos</legend>
      {lines.map((line, index) => {
        const productId = `${baseId}-product-${line.key}`;
        const quantityId = `${baseId}-quantity-${line.key}`;
        return (
          <div key={line.key} className="flex flex-wrap items-end gap-3">
            <div className="flex min-w-56 flex-1 flex-col gap-1">
              <label htmlFor={productId} className="text-sm font-bold">
                Produto {index + 1}
              </label>
              <select
                id={productId}
                name="productId"
                value={line.productId}
                onChange={(event) => update(line.key, { productId: event.target.value })}
                className={inputClass}
              >
                <option value="">Escolha o produto</option>
                {products.map((product) => (
                  <option key={product.id} value={product.id}>
                    {product.name} · {formatPrice(product.price)} · {stampsLabel(product.stampValue)}
                  </option>
                ))}
              </select>
            </div>
            <div className="flex w-28 flex-col gap-1">
              <label htmlFor={quantityId} className="text-sm font-bold">
                Quantidade {index + 1}
              </label>
              <input
                id={quantityId}
                name="quantity"
                type="number"
                inputMode="numeric"
                min={1}
                max={maxQuantity}
                value={line.quantity}
                onChange={(event) => update(line.key, { quantity: event.target.value })}
                className={inputClass}
              />
            </div>
            {lines.length > 1 ? (
              <button
                type="button"
                onClick={() => onChange(lines.filter((other) => other.key !== line.key))}
                className="min-h-11 px-2 font-bold text-accent underline hover:text-accent-strong"
              >
                Remover produto {index + 1}
              </button>
            ) : null}
          </div>
        );
      })}
      {lines.length < maxLines ? (
        <button
          type="button"
          onClick={() => onChange([...lines, newLine()])}
          className="self-start font-bold text-accent underline hover:text-accent-strong"
        >
          Adicionar produto
        </button>
      ) : null}
      <p aria-live="polite" className="text-lg">
        Total <strong className="tabular-nums">{formatPrice(totals.total)}</strong> ·{" "}
        <strong className="tabular-nums">{stampsLabel(totals.stamps)}</strong>
      </p>
    </fieldset>
  );
}
