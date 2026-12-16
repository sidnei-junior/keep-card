import { expect, type Page, test } from "@playwright/test";

test.skip(!!process.env.E2E_API_BASE_URL, "relies on the mock API's seeded production");

async function logIn(page: Page) {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@store.test");
  await page.getByLabel("Senha").fill("admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Compras" })).toBeVisible();
}

test("admin records today's production and corrects it", async ({ page }) => {
  await logIn(page);
  await page.getByRole("link", { name: "Produção" }).click();

  await expect(page).toHaveURL(/\/production$/);
  await expect(page.getByRole("heading", { level: 1, name: "Produção" })).toBeVisible();
  await expect(page.getByRole("link", { name: "Produção" })).toHaveAttribute("aria-current", "page");
  await page.getByRole("textbox", { name: /Dindin Uva/ }).fill("20");
  await page.getByRole("textbox", { name: /Dindin Morango/ }).fill("5");
  await page.getByRole("button", { name: "Salvar produção" }).click();

  await expect(page.getByRole("status")).toContainText("salva: 25 dindins, R$ 45,00.");
  const month = page.getByRole("region", { name: "Produção do mês" });
  await expect(month.getByRole("row").nth(1)).toContainText("25");

  await page.getByRole("textbox", { name: /Dindin Morango/ }).fill("");
  await page.getByRole("button", { name: "Salvar produção" }).click();
  await expect(page.getByRole("status")).toContainText("salva: 20 dindins, R$ 36,00.");
  await expect(month.getByRole("row").nth(1)).toContainText("R$ 36,00");
});

test("admin opens a past day from the month list", async ({ page }) => {
  await logIn(page);
  await page.goto("/production?day=2026-11-01&month=2026-11");

  const month = page.getByRole("region", { name: "Produção do mês" });
  await expect(month).toContainText("Novembro 2026");
  await month.getByRole("link", { name: "sex., 20/11" }).click();

  await expect(page).toHaveURL(/day=2026-11-20&month=2026-11$/);
  await expect(page.getByRole("heading", { name: "Anotar produção · sex., 20/11" })).toBeVisible();
  await expect(page.getByRole("textbox", { name: /Dindin Uva/ })).toHaveValue("30");
  await expect(page.getByText("R$ 1,50 cada")).toBeVisible();
  await expect(month.getByRole("row", { name: /Total/ })).toContainText("R$ 69,00");
});

test("a future day in the URL opens today", async ({ page }) => {
  await logIn(page);
  await page.goto("/production?day=2999-01-01");

  await expect(page.getByLabel("Dia")).not.toHaveValue("2999-01-01");
  await expect(page.getByRole("button", { name: "Salvar produção" })).toBeVisible();
});
