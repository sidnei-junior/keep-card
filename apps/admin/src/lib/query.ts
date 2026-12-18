/** Builds a query string that leaves empty values out and keeps list commas readable, as in `products=a,b`. */
export function queryOf(params: Record<string, string | string[]>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    const text = Array.isArray(value) ? value.join(",") : value;
    if (text !== "") {
      search.set(key, text);
    }
  }
  return search.toString().replaceAll("%2C", ",");
}
