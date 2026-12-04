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

test("admin issues a card to an existing customer and to a new one", async ({ page }) => {
  await page.goto("/cards");
  await page.getByRole("link", { name: "Emitir card" }).click();

  await page.getByRole("textbox", { name: "Nome do cliente" }).fill("ana");
  await page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Ana/ }).click();
  await expect(page.getByText("ana@example.com").filter({ visible: true })).toBeVisible();
  await page.getByRole("button", { name: "Emitir card" }).click();

  const issued = page.getByRole("status");
  await expect(issued).toContainText(/#0000\d/);
  await expect(issued).toContainText("Card emitido para Ana");

  await page.getByRole("button", { name: "Emitir outro" }).click();
  await page.getByRole("textbox", { name: "Nome do cliente" }).fill("Zeca Novo");
  await page.getByRole("textbox", { name: "Telefone (opcional)" }).fill("(84) 3322-1100");
  await page.getByRole("button", { name: "Emitir para cliente novo" }).click();
  await expect(page.getByRole("status")).toContainText("Card emitido para Zeca Novo");

  await page.getByRole("link", { name: "Ver cards" }).click();
  const zecaRow = page.getByRole("row", { name: /Zeca Novo/ });
  await expect(zecaRow).toContainText("Sem conta");
  await expect(zecaRow).toContainText("(84) 3322-1100");
});

test("issuing without a customer explains what is missing", async ({ page }) => {
  await page.goto("/cards/new");

  await page.getByRole("button", { name: "Emitir para cliente novo" }).click();

  await expect(page.getByRole("alert").filter({ hasText: "Informe" })).toHaveText(
    "Informe o nome do cliente ou escolha um da lista.",
  );
});

test("admin finds a customer by part of the phone", async ({ page }) => {
  await page.goto("/cards/new");

  await page.getByRole("textbox", { name: "Nome do cliente" }).fill("99818");

  const results = page.getByRole("list", { name: "Clientes encontrados" });
  await expect(results.getByRole("button", { name: /Bia Balcão/ })).toContainText("(84) 99818-3984");
});

test("admin links an anonymous customer to an account", async ({ page }) => {
  await page.goto("/cards/new");
  await page.getByRole("textbox", { name: "Nome do cliente" }).fill("Lia Vínculo");
  await page.getByRole("button", { name: "Emitir para cliente novo" }).click();
  await page.getByRole("link", { name: "Ver cards" }).click();

  await page
    .getByRole("row", { name: /Lia Vínculo/ })
    .getByRole("link", { name: "Vincular conta" })
    .click();
  await expect(page.getByRole("heading", { level: 1, name: "Vincular conta" })).toBeVisible();
  await page.getByRole("textbox", { name: "Buscar conta" }).fill("ana@");
  await page.getByRole("list", { name: "Contas encontradas" }).getByRole("button", { name: /Ana/ }).click();
  await page.getByRole("button", { name: "Vincular conta" }).click();

  await expect(page).toHaveURL(/\/cards$/);
  await expect(page.getByRole("row", { name: /Lia Vínculo/ })).toContainText("ana@example.com");
});
