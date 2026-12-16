import { expect, test } from "@playwright/test";

test.skip(!!process.env.E2E_API_BASE_URL, "relies on the mock API's seeded products");

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@store.test");
  await page.getByLabel("Senha").fill("admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Compras" })).toBeVisible();
});

test("admin opens the product list from the menu", async ({ page }) => {
  await page.getByRole("link", { name: "Produtos" }).click();

  await expect(page).toHaveURL(/\/products$/);
  await expect(page.getByRole("heading", { level: 1, name: "Produtos" })).toBeVisible();
  await expect(page.getByRole("link", { name: "Produtos" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByRole("row", { name: /Dindin Uva/ })).toContainText("R$ 3,00");
  await expect(page.getByRole("row", { name: /Dindin Morango/ })).toContainText("10 carimbos");
  await expect(page.getByRole("row", { name: /Dindin Morango/ })).toContainText("R$ 1,80");
});

test("admin creates a reward and then deactivates it", async ({ page }) => {
  await page.goto("/products");
  await page.getByRole("link", { name: "Novo produto" }).click();

  await page.getByRole("textbox", { name: "Nome" }).fill("Dindin Coco");
  await page.getByRole("textbox", { name: "Preço (R$)" }).fill("3,5");
  await page.getByRole("textbox", { name: "Custo de produção (R$)" }).fill("1,2");
  await expect(page.getByRole("radio", { name: "Azul" })).toBeChecked();
  await page.getByText("Verde-água").click();
  await page.getByRole("textbox", { name: "Carimbos por unidade" }).fill("1");
  await page.getByRole("checkbox", { name: "Pode ser resgatado como prêmio" }).check();
  await page.getByRole("textbox", { name: "Custo do prêmio (carimbos)" }).fill("12");
  await page.getByRole("button", { name: "Salvar" }).click();

  await expect(page).toHaveURL(/\/products$/);
  const row = page.getByRole("row", { name: /Dindin Coco/ });
  await expect(row).toContainText("R$ 3,50");
  await expect(row).toContainText("12 carimbos");
  await expect(row).toContainText("Ativo");

  await row.getByRole("link", { name: "Dindin Coco" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Dindin Coco" })).toBeVisible();
  await expect(page.getByRole("textbox", { name: "Preço (R$)" })).toHaveValue("3,50");
  await expect(page.getByRole("textbox", { name: "Custo de produção (R$)" })).toHaveValue("1,20");
  await expect(page.getByRole("radio", { name: "Verde-água" })).toBeChecked();
  await page.getByRole("checkbox", { name: "Ativo" }).uncheck();
  await page.getByRole("button", { name: "Salvar" }).click();

  await expect(page).toHaveURL(/\/products$/);
  await expect(page.getByRole("row", { name: /Dindin Coco/ })).toContainText("Inativo");
});

test("form shows invalid fields and names already in use", async ({ page }) => {
  await page.goto("/products/new");

  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByRole("textbox", { name: "Nome" })).toHaveAccessibleDescription("Informe o nome.");
  await expect(page.getByRole("textbox", { name: "Preço (R$)" })).toHaveAttribute("aria-invalid", "true");

  await page.getByRole("textbox", { name: "Nome" }).fill("dindin uva");
  await page.getByRole("textbox", { name: "Preço (R$)" }).fill("3");
  await page.getByRole("textbox", { name: "Custo de produção (R$)" }).fill("1");
  await page.getByRole("textbox", { name: "Carimbos por unidade" }).fill("1");
  await page.getByRole("button", { name: "Salvar" }).click();

  await expect(page.getByRole("textbox", { name: "Nome" })).toHaveAccessibleDescription(
    "Já existe um produto com este nome.",
  );
  await expect(page.getByRole("textbox", { name: "Nome" })).toHaveValue("dindin uva");
});

test("unknown products show a not found message", async ({ page }) => {
  await page.goto("/products/missing");

  await expect(page.getByRole("heading", { level: 1, name: "Produto não encontrado" })).toBeVisible();
  await page.getByRole("link", { name: "Ver produtos" }).click();
  await expect(page).toHaveURL(/\/products$/);
});
