"use client";

import { useRouter } from "next/navigation";
import { useId } from "react";

/** Opens another day as soon as one is picked; the month list follows the chosen day. */
export function DayPicker({ day, today }: { day: string; today: string }) {
  const router = useRouter();
  const inputId = useId();
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={inputId} className="font-bold">
        Dia
      </label>
      <input
        id={inputId}
        type="date"
        value={day}
        max={today}
        onChange={(event) => {
          const chosen = event.target.value;
          if (chosen && chosen <= today) {
            router.push(`/production?${new URLSearchParams({ day: chosen })}`, { scroll: false });
          }
        }}
        className="min-h-11 w-fit rounded-xl border border-line bg-surface px-3"
      />
    </div>
  );
}
