import type { Metadata } from "next";

import { RedeemForm } from "@/components/redeem-form";

export const metadata: Metadata = { title: "Resgatar prêmio · keep·card" };

export default function RedeemPage() {
  return (
    <>
      <div className="flex flex-col gap-1">
        <h1 className="font-display text-4xl font-bold">Resgatar prêmio</h1>
        <p className="text-ink-muted">
          Os carimbos saem dos cards mais antigos do cliente primeiro. Frações de carimbo também contam.
        </p>
      </div>
      <RedeemForm />
    </>
  );
}
