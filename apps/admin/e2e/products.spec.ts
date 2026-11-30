import { expect, test } from "@playwright/test";

test.skip(!!process.env.E2E_API_BASE_URL, "relies on the mock API's seeded products");

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@store.test");
  await page.getByLabel("Senha").fill("admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Painel" })).toBeVisible();
});

test("admin opens the product list from the menu", async ({ page }) => {
  await page.getByRole("link", { name: "Produtos" }).click();

  await expect(page).toHaveURL(/\/products$/);
  await expect(page.getByRole("heading", { level: 1, name: "Produtos" })).toBeVisible();
  await expect(page.getByRole("link", { name: "Produtos" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("row", { name: /Dindin Uva/ })).toContainText("R$ 3,00");
  await expect(page.getByRole("row", { name: /Dindin Morango/ })).toContainText("10 carimbos");
});
