import { expect, test } from "@playwright/test";

test.skip(!!process.env.E2E_API_BASE_URL, "relies on the mock API's seeded purchases");

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@store.test");
  await page.getByLabel("Senha").fill("admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Painel", exact: true })).toBeVisible();
});

test("admin opens the purchase list from the menu", async ({ page }) => {
  await page.getByRole("link", { name: "Compras" }).click();

  await expect(page).toHaveURL(/\/purchases$/);
  await expect(page.getByRole("heading", { level: 1, name: "Compras" })).toBeVisible();
  const row = page.getByRole("row", { name: /30\/11\/2026/ });
  await expect(row).toContainText("Ana");
  await expect(row).toContainText("11× Dindin Uva");
  await expect(row).toContainText("7,7");
});

test("the card list shows each card's stamps", async ({ page }) => {
  await page.goto("/cards");

  await expect(page.getByRole("row", { name: /#00002/ })).toContainText("7,7 de 10");
});
