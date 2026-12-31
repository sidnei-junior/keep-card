const isoDay = /^\d{4}-\d{2}-\d{2}$/u;

/** Whether a text is a real day written as `2026-12-15`. */
export function isCalendarDay(text: string): boolean {
  if (!isoDay.test(text)) {
    return false;
  }
  const date = new Date(`${text}T00:00:00Z`);
  return !Number.isNaN(date.getTime()) && date.toISOString().startsWith(text);
}
