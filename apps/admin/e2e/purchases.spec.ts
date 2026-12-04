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

test("admin registers a purchase that fills a card and opens the next", async ({ page }) => {
  await page.goto("/purchases");
  await page.getByRole("link", { name: "Registrar compra" }).click();

  await page.getByRole("textbox", { name: "Cliente" }).fill("ana@");
  await page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Ana/ }).click();
  await page
    .getByRole("combobox", { name: "Produto 1" })
    .selectOption({ label: "Dindin Uva · R$ 3,00 · 0,7 carimbos" });
  await page.getByRole("spinbutton", { name: "Quantidade 1" }).fill("5");
  await expect(page.getByText("3,5 carimbos")).toBeVisible();
  await page.getByRole("button", { name: "Registrar compra" }).click();

  const registered = page.getByRole("status");
  await expect(registered).toContainText("Compra registrada para Ana: +3,5 carimbos.");
  await expect(registered).toContainText("#00002 · 10 de 10 · cheio");
  await expect(registered).toContainText("1,2 de 10");

  await page.getByRole("link", { name: "Ver compras" }).click();
  await expect(page.getByRole("row", { name: /5× Dindin Uva/ })).toContainText("Ana");
});

test("registering without a product explains what is missing", async ({ page }) => {
  await page.goto("/purchases/new");

  await page.getByRole("textbox", { name: "Cliente" }).fill("Bia");
  await page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Bia/ }).click();
  await page.getByRole("button", { name: "Registrar compra" }).click();

  await expect(page.getByRole("alert").filter({ hasText: "produto" })).toHaveText("Adicione pelo menos um produto.");
});
