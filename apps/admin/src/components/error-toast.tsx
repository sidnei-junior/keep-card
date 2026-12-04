"use client";

import { useEffect, useState } from "react";

const visibleMs = 8000;

/**
 * Floating error for a form, easy to notice even when the form is long. Each new action state shows it again, even
 * with the same message, because the state object changes on every submission.
 */
export function ErrorToast({ state, id }: { state: { error?: string }; id?: string }) {
  const [dismissed, setDismissed] = useState<object | undefined>();
  const open = Boolean(state.error) && dismissed !== state;

  useEffect(() => {
    if (!open) {
      return;
    }
    const timer = setTimeout(() => setDismissed(state), visibleMs);
    return () => clearTimeout(timer);
  }, [open, state]);

  if (!open) {
    return null;
  }
  return (
    <div className="fixed inset-x-4 bottom-6 z-50 flex items-start gap-3 rounded-card border-2 border-alert bg-surface p-4 shadow-lg sm:right-6 sm:left-auto sm:max-w-md">
      <p id={id} role="alert" className="flex-1 font-bold text-alert">
        {state.error}
      </p>
      <button
        type="button"
        onClick={() => setDismissed(state)}
        aria-label="Fechar aviso"
        className="-m-2 min-h-11 min-w-11 rounded-full font-extrabold text-ink-muted hover:text-ink"
      >
        ×
      </button>
    </div>
  );
}
