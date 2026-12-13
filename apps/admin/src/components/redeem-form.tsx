"use client";

import Link from "next/link";
import { useActionState, useEffect, useId, useState } from "react";

import {
  loadRewardsAction,
  redeemAction,
  type RedeemState,
  type RewardsState,
} from "@/app/(dashboard)/redemptions/actions";
import type { CardOwner } from "@/lib/cards-api";
import { formatCardNumber, formatCardStamps, formatStampCount, formatStamps } from "@/lib/format";

import {
  inputClass,
  ownerDetail,
  primaryButtonClass,
  secondaryButtonClass,
  useCustomerSearch,
} from "./customer-search";
import { ErrorToast } from "./error-toast";

function Redeemed({
  redeemed,
  onRedeemAnother,
}: {
  redeemed: NonNullable<RedeemState["redeemed"]>;
  onRedeemAnother: () => void;
}) {
  return (
    <section role="status" className="flex max-w-xl flex-col gap-4 rounded-card border border-line bg-surface p-6">
      <p className="text-lg">
        <strong>{redeemed.productName}</strong> resgatado para <strong>{redeemed.customerName}</strong>:{" "}
        <strong className="tabular-nums">−{formatStampCount(redeemed.cost)}</strong>.
      </p>
      <ul aria-label="Cards do cliente" className="flex flex-col gap-1">
        {redeemed.cards.map((card) => (
          <li key={card.id} className="tabular-nums">
            <span className="font-display font-bold">{formatCardNumber(card.number)}</span> ·{" "}
            {formatCardStamps(card.stamps, card.stampCapacity)}
            {card.redeemed > 0 ? ` · ${formatStamps(card.redeemed)} resgatados` : ""}
          </li>
        ))}
      </ul>
      <div className="flex flex-wrap gap-3">
        <button type="button" onClick={onRedeemAnother} className={primaryButtonClass}>
          Fazer outro resgate
        </button>
        <Link href="/redemptions" className={secondaryButtonClass}>
          Ver resgates
        </Link>
      </div>
    </section>
  );
}

function useRewards(customer: CardOwner | undefined): RewardsState | undefined {
  const [loaded, setLoaded] = useState<{ customerId: string; state: RewardsState } | undefined>();
  useEffect(() => {
    if (!customer || customer.anonymous) {
      return;
    }
    let current = true;
    loadRewardsAction(customer.id).then((state) => {
      if (current) {
        setLoaded({ customerId: customer.id, state });
      }
    });
    return () => {
      current = false;
    };
  }, [customer]);
  return customer && loaded?.customerId === customer.id ? loaded.state : undefined;
}

function RewardChoices({ rewards }: { rewards: NonNullable<RewardsState["rewards"]> }) {
  if (rewards.rewards.length === 0) {
    return (
      <p className="rounded-card border border-line bg-surface p-4 text-ink-muted">
        Nenhum prêmio ativo. Defina o custo em carimbos de um produto para ele virar prêmio.
      </p>
    );
  }
  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-2 font-bold">Prêmio</legend>
      {rewards.rewards.map((reward) => {
        const affordable = reward.missing === 0;
        return (
          <label
            key={reward.productId}
            className={`flex min-h-11 items-center gap-3 rounded-xl border border-line bg-surface px-3 ${
              affordable ? "hover:border-accent" : "text-ink-muted"
            }`}
          >
            <input type="radio" name="productId" value={reward.productId} disabled={!affordable} />
            <span className="flex-1 font-bold">{reward.name}</span>
            <span className="text-sm tabular-nums">
              {formatStampCount(reward.cost)}
              {affordable ? "" : ` · faltam ${formatStamps(reward.missing)}`}
            </span>
          </label>
        );
      })}
    </fieldset>
  );
}

function RedeemFields({ onRedeemAnother }: { onRedeemAnother: () => void }) {
  const [state, formAction, pending] = useActionState<RedeemState, FormData>(redeemAction, {});
  const [query, setQuery] = useState("");
  const [selected, setSelected] = useState<CardOwner | undefined>();
  const customers = useCustomerSearch(query, !selected);
  const rewards = useRewards(selected);
  const searchId = useId();
  const errorId = useId();

  if (state.redeemed) {
    return <Redeemed redeemed={state.redeemed} onRedeemAnother={onRedeemAnother} />;
  }

  return (
    <form action={formAction} noValidate className="flex max-w-2xl flex-col gap-6">
      {selected ? (
        <div className="flex flex-col gap-3 rounded-card border border-line bg-surface p-4">
          <input type="hidden" name="customerId" value={selected.id} />
          <p>
            Resgate para <strong>{selected.name}</strong>{" "}
            <span className="text-ink-muted">({ownerDetail(selected)})</span>
          </p>
          {rewards?.rewards ? (
            <p className="tabular-nums">
              Carimbos disponíveis: <strong>{formatStamps(rewards.rewards.available)}</strong>
            </p>
          ) : null}
          <button
            type="button"
            onClick={() => setSelected(undefined)}
            className="self-start font-bold text-accent underline hover:text-accent-strong"
          >
            Trocar cliente
          </button>
        </div>
      ) : (
        <div className="flex flex-col gap-1.5">
          <label htmlFor={searchId} className="font-bold">
            Cliente
          </label>
          <input
            id={searchId}
            autoComplete="off"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            className={inputClass}
          />
          <span className="text-sm text-ink-muted">
            Busque por nome, e-mail, telefone ou número do card. Só clientes com conta podem resgatar.
          </span>
          {customers.length > 0 ? (
            <ul aria-label="Clientes encontrados" className="mt-2 flex flex-col gap-2">
              {customers.map((customer) => (
                <li key={customer.id}>
                  <button
                    type="button"
                    disabled={customer.anonymous}
                    onClick={() => setSelected(customer)}
                    className="flex min-h-11 w-full items-center justify-between gap-3 rounded-xl border border-line bg-surface px-3 text-left hover:border-accent disabled:text-ink-muted disabled:hover:border-line"
                  >
                    <span className="font-bold">{customer.name}</span>
                    <span className="text-sm text-ink-muted">{ownerDetail(customer)}</span>
                  </button>
                </li>
              ))}
            </ul>
          ) : null}
        </div>
      )}
      {rewards?.error ? (
        <p role="alert" className="font-bold text-alert">
          {rewards.error}
        </p>
      ) : null}
      {rewards?.rewards ? <RewardChoices rewards={rewards.rewards} /> : null}
      <ErrorToast state={state} id={errorId} />
      <div className="flex flex-wrap gap-3">
        <button
          type="submit"
          disabled={pending || !rewards?.rewards}
          aria-describedby={state.error ? errorId : undefined}
          className={primaryButtonClass}
        >
          {pending ? "Resgatando…" : "Resgatar prêmio"}
        </button>
        <Link href="/redemptions" className={secondaryButtonClass}>
          Cancelar
        </Link>
      </div>
    </form>
  );
}

export function RedeemForm() {
  const [attempt, setAttempt] = useState(0);
  return <RedeemFields key={attempt} onRedeemAnother={() => setAttempt((value) => value + 1)} />;
}
