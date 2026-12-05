import { expect, test } from "@playwright/test";

test.skip(!!process.env.E2E_API_BASE_URL, "relies on the mock API's seeded customers and rewards");

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@store.test");
  await page.getByLabel("Senha").fill("admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Painel", exact: true })).toBeVisible();
});

test("admin redeems a reward for a customer with an account and cancels it", async ({ page }) => {
  await page.getByRole("link", { name: "Resgates" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Resgates" })).toBeVisible();
  await page.getByRole("link", { name: "Resgatar prêmio" }).click();

  await page.getByRole("textbox", { name: "Cliente" }).fill("ana@");
  await page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Ana/ }).click();
  await expect(page.getByText("Carimbos disponíveis:")).toBeVisible();
  await page.getByRole("radio", { name: /Picolé Prêmio/ }).check();
  await page.getByRole("button", { name: "Resgatar prêmio" }).click();

  await expect(page.getByRole("status")).toContainText("Picolé Prêmio resgatado para Ana: −5 carimbos.");
  await expect(page.getByRole("list", { name: "Cards do cliente" })).toContainText("5 resgatados");

  await page.getByRole("link", { name: "Ver resgates" }).click();
  const row = page.getByRole("row", { name: /Picolé Prêmio/ }).first();
  await row.getByRole("button", { name: "Cancelar resgate de Picolé Prêmio" }).click();
  await row.getByRole("button", { name: "Sim, cancelar" }).click();
  await expect(page.getByRole("row", { name: /Picolé Prêmio/ }).first()).toContainText("Cancelado");
});

test("customers without an account cannot be chosen", async ({ page }) => {
  await page.goto("/redemptions/new");

  await page.getByRole("textbox", { name: "Cliente" }).fill("Bia");
  await expect(
    page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Bia/ }),
  ).toBeDisabled();
});
