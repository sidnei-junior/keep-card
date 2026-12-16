"use client";

import Link from "next/link";
import { useActionState, useId, useState } from "react";

import { saveProductAction } from "@/app/(dashboard)/products/actions";
import { colorNames, colorSwatches, productColors } from "@/lib/product-colors";
import type { ProductFormField, ProductFormState, ProductFormValues } from "@/lib/product-form";

import { ErrorToast } from "./error-toast";

const inputClass = "min-h-11 rounded-xl border border-line bg-surface px-3 font-normal";
const hintClass = "text-sm text-ink-muted";
const checkboxClass = "size-5 accent-accent";

type FieldProps = {
  field: ProductFormField;
  label: string;
  value: string;
  error?: string;
  hint?: string;
  inputMode?: "decimal" | "numeric";
  placeholder?: string;
};

function Field({ field, label, value, error, hint, inputMode, placeholder }: FieldProps) {
  const inputId = `${useId()}${field}`;
  const hintId = `${inputId}-hint`;
  const errorId = `${inputId}-error`;
  const describedBy = [hint ? hintId : undefined, error ? errorId : undefined].filter(Boolean).join(" ");
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={inputId} className="font-bold">
        {label}
      </label>
      <input
        id={inputId}
        name={field}
        required
        inputMode={inputMode}
        placeholder={placeholder}
        defaultValue={value}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy || undefined}
        className={inputClass}
      />
      {hint ? (
        <span id={hintId} className={hintClass}>
          {hint}
        </span>
      ) : null}
      {error ? (
        <span id={errorId} className="text-sm font-bold text-alert">
          {error}
        </span>
      ) : null}
    </div>
  );
}

function ColorPicker({ value, error }: { value: string; error?: string }) {
  const errorId = `${useId()}color-error`;
  return (
    <fieldset
      className="flex flex-col gap-3 rounded-card border border-line bg-surface p-4"
      aria-describedby={error ? errorId : undefined}
    >
      <legend className="px-1 font-bold">Cor</legend>
      <span className={hintClass}>Aparece nos gráficos do painel.</span>
      <div className="grid grid-cols-[repeat(auto-fill,minmax(8.5rem,1fr))] gap-2">
        {productColors.map((color) => (
          <label
            key={color}
            className="flex min-h-11 cursor-pointer items-center gap-2 rounded-xl border border-line px-3 whitespace-nowrap has-checked:border-accent has-checked:bg-accent-soft has-focus-visible:outline-2 has-focus-visible:outline-accent"
          >
            <input type="radio" name="color" value={color} defaultChecked={value === color} className="sr-only" />
            <span className={`size-5 shrink-0 rounded-full ${colorSwatches[color]}`} aria-hidden="true" />
            {colorNames[color]}
          </label>
        ))}
      </div>
      {error ? (
        <span id={errorId} className="text-sm font-bold text-alert">
          {error}
        </span>
      ) : null}
    </fieldset>
  );
}

export function ProductForm({ id, initialValues }: { id?: string; initialValues: ProductFormValues }) {
  const [state, formAction, pending] = useActionState<ProductFormState, FormData>(saveProductAction, {
    values: initialValues,
  });
  const values = state.values ?? initialValues;
  const errors = state.fieldErrors ?? {};
  const [isReward, setIsReward] = useState(values.isReward);
  const activeHintId = `${useId()}active-hint`;

  return (
    <form action={formAction} noValidate className="flex max-w-xl flex-col gap-5">
      {id ? <input type="hidden" name="id" value={id} /> : null}
      <Field field="name" label="Nome" value={values.name} error={errors.name} />
      <div className="grid gap-5 sm:grid-cols-2">
        <Field
          field="price"
          label="Preço (R$)"
          value={values.price}
          error={errors.price}
          inputMode="decimal"
          placeholder="3,50"
        />
        <Field
          field="productionCost"
          label="Custo de produção (R$)"
          value={values.productionCost}
          error={errors.productionCost}
          hint="Quanto custa fazer uma unidade."
          inputMode="decimal"
          placeholder="1,80"
        />
        <Field
          field="stampValue"
          label="Carimbos por unidade"
          value={values.stampValue}
          error={errors.stampValue}
          hint="Use 0 para produtos que não dão carimbo."
          inputMode="numeric"
          placeholder="1"
        />
      </div>
      <ColorPicker value={values.color} error={errors.color} />
      <fieldset className="flex flex-col gap-3 rounded-card border border-line bg-surface p-4">
        <legend className="px-1 font-bold">Prêmio</legend>
        <label className="flex min-h-11 items-center gap-3 font-bold">
          <input
            type="checkbox"
            name="isReward"
            checked={isReward}
            onChange={(event) => setIsReward(event.target.checked)}
            className={checkboxClass}
          />
          Pode ser resgatado como prêmio
        </label>
        {isReward ? (
          <Field
            field="rewardCost"
            label="Custo do prêmio (carimbos)"
            value={values.rewardCost}
            error={errors.rewardCost}
            inputMode="numeric"
            placeholder="20"
          />
        ) : null}
      </fieldset>
      <div className="flex flex-col gap-1">
        <label className="flex min-h-11 items-center gap-3 font-bold">
          <input
            type="checkbox"
            name="active"
            defaultChecked={values.active}
            aria-describedby={activeHintId}
            className={checkboxClass}
          />
          Ativo
        </label>
        <span id={activeHintId} className={hintClass}>
          Produtos inativos não aparecem nas compras nem nos prêmios.
        </span>
      </div>
      <ErrorToast state={state} />
      <div className="flex flex-wrap gap-3">
        <button
          type="submit"
          disabled={pending}
          className="min-h-12 rounded-full bg-accent px-6 font-extrabold text-on-accent hover:bg-accent-strong disabled:opacity-60"
        >
          {pending ? "Salvando…" : "Salvar"}
        </button>
        <Link
          href="/products"
          className="inline-flex min-h-12 items-center rounded-full border border-line px-6 font-bold text-ink no-underline hover:bg-surface"
        >
          Cancelar
        </Link>
      </div>
    </form>
  );
}
