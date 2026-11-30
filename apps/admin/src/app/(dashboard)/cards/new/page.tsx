import type { Metadata } from "next";

import { IssueCardForm } from "@/components/issue-card-form";

export const metadata: Metadata = { title: "Emitir card · keep·card" };

export default function IssueCardPage() {
  return (
    <>
      <div className="flex flex-col gap-1">
        <h1 className="font-display text-4xl font-bold">Emitir card</h1>
        <p className="text-ink-muted">O número é gerado na hora, em sequência.</p>
      </div>
      <IssueCardForm />
    </>
  );
}
