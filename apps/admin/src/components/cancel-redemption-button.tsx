"use client";

import { useActionState, useState } from "react";

import { cancelRedemptionAction, type CancelRedemptionState } from "@/app/(dashboard)/redemptions/actions";

import { ErrorToast } from "./error-toast";

export function CancelRedemptionButton({ id, productName }: { id: string; productName: string }) {
  const [state, cancelAction, pending] = useActionState<CancelRedemptionState, FormData>(
    cancelRedemptionAction.bind(null, id),
    {},
  );
  const [confirming, setConfirming] = useState(false);

  return (
    <>
      <ErrorToast state={state} />
      {confirming ? (
        <form action={cancelAction} className="flex flex-wrap justify-end gap-2">
          <button
            type="submit"
            disabled={pending}
            className="min-h-11 rounded-full bg-alert px-4 font-extrabold text-on-accent disabled:opacity-60"
          >
            {pending ? "Cancelando…" : "Sim, cancelar"}
          </button>
          <button
            type="button"
            onClick={() => setConfirming(false)}
            className="min-h-11 rounded-full border border-line px-4 font-bold"
          >
            Não
          </button>
        </form>
      ) : (
        <button
          type="button"
          onClick={() => setConfirming(true)}
          aria-label={`Cancelar resgate de ${productName}`}
          className="min-h-11 rounded-full border border-line px-4 font-bold hover:bg-cream"
        >
          Cancelar
        </button>
      )}
    </>
  );
}
