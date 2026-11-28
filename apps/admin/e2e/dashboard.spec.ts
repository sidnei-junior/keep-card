import { expect, test } from "@playwright/test";

const expectedStatus = process.env.E2E_API_BASE_URL ? "API online" : "API offline";

test("dashboard shows the navigation and the API status", async ({ page }) => {
  await page.goto("/");

  await expect(page.getByRole("heading", { level: 1, name: "Painel" })).toBeVisible();
  await expect(page.getByRole("navigation", { name: "Menu principal" })).toBeVisible();
  await expect(page.getByRole("status")).toHaveText(expectedStatus);
});
