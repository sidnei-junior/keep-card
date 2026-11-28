import { fetchApiStatus } from "@/lib/api-health";

const labels = {
  up: { text: "API online", dot: "bg-success" },
  down: { text: "API offline", dot: "bg-alert" },
} as const;

export async function ApiStatus() {
  const status = await fetchApiStatus();
  const { text, dot } = labels[status];
  return (
    <span
      role="status"
      data-testid="api-status"
      data-status={status}
      className="inline-flex items-center gap-2 rounded-full border border-line bg-surface px-3 py-1.5 text-sm font-bold"
    >
      <span aria-hidden="true" className={`size-2.5 rounded-full ${dot}`} />
      {text}
    </span>
  );
}

export function ApiStatusFallback() {
  return (
    <span className="inline-flex items-center gap-2 rounded-full border border-line bg-surface px-3 py-1.5 text-sm font-bold text-ink-muted">
      Verificando API…
    </span>
  );
}
