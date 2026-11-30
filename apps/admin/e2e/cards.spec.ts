import { expect, test } from "@playwright/test";

test.skip(!!process.env.E2E_API_BASE_URL, "relies on the mock API's seeded cards");

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@store.test");
  await page.getByLabel("Senha").fill("admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Painel", exact: true })).toBeVisible();
});

test("admin opens the card list from the menu", async ({ page }) => {
  await page.getByRole("link", { name: "Cards" }).click();

  await expect(page).toHaveURL(/\/cards$/);
  await expect(page.getByRole("heading", { level: 1, name: "Cards" })).toBeVisible();
  await expect(page.getByRole("row", { name: /#00002/ })).toContainText("ana@example.com");
  await expect(page.getByRole("row", { name: /#00001/ })).toContainText("Sem conta");
});
