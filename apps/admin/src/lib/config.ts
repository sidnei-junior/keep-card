const defaultApiBaseUrl = "http://localhost:8080";

export function apiBaseUrl(): string {
  return process.env.API_BASE_URL ?? defaultApiBaseUrl;
}
