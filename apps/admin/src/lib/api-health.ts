import { apiBaseUrl } from "./config";

export type ApiStatus = "up" | "down";

const healthTimeoutMs = 3000;

export async function fetchApiStatus(): Promise<ApiStatus> {
  try {
    const response = await fetch(`${apiBaseUrl()}/actuator/health`, {
      signal: AbortSignal.timeout(healthTimeoutMs),
    });
    if (!response.ok) {
      return "down";
    }
    const body: { status?: string } = await response.json();
    return body.status === "UP" ? "up" : "down";
  } catch {
    return "down";
  }
}
