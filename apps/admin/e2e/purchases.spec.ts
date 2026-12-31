import { expect, test } from "@playwright/test";

test.skip(!!process.env.E2E_API_BASE_URL, "relies on the mock API's seeded purchases");

test.beforeEach(async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@store.test");
  await page.getByLabel("Senha").fill("admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Compras" })).toBeVisible();
});

test("admin opens the purchase list from the menu", async ({ page }) => {
  await page.getByRole("link", { name: "Compras" }).click();

  await expect(page).toHaveURL(/\/purchases$/);
  await expect(page.getByRole("heading", { level: 1, name: "Compras" })).toBeVisible();
  const row = page.getByRole("row", { name: /30\/11\/2026/ });
  await expect(row).toContainText("Ana");
  await expect(row).toContainText("8× Dindin Uva");
  await expect(row).toContainText("R$ 24,00");
});

test("the card list shows each card's stamps", async ({ page }) => {
  await page.goto("/cards");

  await expect(page.getByRole("row", { name: /#00002/ })).toContainText("8 de 10");
});

test("admin registers a purchase that fills a card and opens the next", async ({ page }) => {
  await page.goto("/purchases");
  await page.getByRole("link", { name: "Registrar compra" }).click();

  await page.getByRole("textbox", { name: "Cliente" }).fill("ana@");
  await page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Ana/ }).click();
  await page.getByRole("combobox", { name: "Produto 1" }).selectOption({ label: "Dindin Uva · R$ 3,00 · 1 carimbo" });
  await page.getByRole("spinbutton", { name: "Quantidade 1" }).fill("5");
  await expect(page.getByText("5 carimbos")).toBeVisible();
  await page.getByRole("button", { name: "Registrar compra" }).click();

  const registered = page.getByRole("status");
  await expect(registered).toContainText("Compra registrada para Ana: +5 carimbos.");
  await expect(registered).toContainText("#00002 · 10 de 10 · cheio");
  await expect(registered).toContainText("3 de 10");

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

test("admin corrects a purchase and then cancels it", async ({ page }) => {
  await page.goto("/purchases/new");
  await page.getByRole("textbox", { name: "Cliente" }).fill("Bia");
  await page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Bia/ }).click();
  await page.getByRole("combobox", { name: "Produto 1" }).selectOption({ label: "Dindin Uva · R$ 3,00 · 1 carimbo" });
  await page.getByRole("spinbutton", { name: "Quantidade 1" }).fill("2");
  await page.getByRole("button", { name: "Registrar compra" }).click();
  await page.getByRole("link", { name: "Ver compras" }).click();

  const row = page.getByRole("row", { name: /2× Dindin Uva/ }).filter({ hasText: "Bia Balcão" });
  await row.getByRole("link").click();
  await expect(page.getByRole("heading", { level: 1, name: /Compra de/ })).toBeVisible();
  await page.getByRole("spinbutton", { name: "Quantidade 1" }).fill("4");
  await page.getByRole("button", { name: "Salvar alterações" }).click();

  await expect(page).toHaveURL(/\/purchases$/);
  const corrected = page.getByRole("row", { name: /4× Dindin Uva/ }).filter({ hasText: "Bia Balcão" });
  await expect(corrected).toContainText("R$ 12,00");

  await corrected.getByRole("link").click();
  await page.getByRole("button", { name: "Cancelar compra" }).click();
  await page.getByRole("button", { name: "Sim, cancelar compra" }).click();

  await expect(page).toHaveURL(/\/purchases$/);
  await expect(page.getByRole("row", { name: /4× Dindin Uva/ }).filter({ hasText: "Bia Balcão" })).toContainText(
    "Cancelada",
  );
});

test("unknown purchases show a not found message", async ({ page }) => {
  await page.goto("/purchases/u-404");

  await expect(page.getByRole("heading", { name: "Compra não encontrada" })).toBeVisible();
});

test("admin registers the first purchase of a new customer", async ({ page }) => {
  await page.goto("/purchases/new");

  await page.getByRole("textbox", { name: "Cliente" }).fill("Lia Primeira");
  await page.getByRole("button", { name: "Cliente novo" }).click();
  await page.getByRole("textbox", { name: "Telefone (opcional)" }).fill("(84) 3322-1100");
  await page.getByRole("combobox", { name: "Produto 1" }).selectOption({ label: "Dindin Uva · R$ 3,00 · 1 carimbo" });
  await page.getByRole("button", { name: "Registrar compra" }).click();

  const registered = page.getByRole("status");
  await expect(registered).toContainText("Compra registrada para Lia Primeira: +1 carimbo.");
  await expect(registered).toContainText("1 de 10");

  await page.goto("/cards");
  await expect(page.getByRole("row", { name: /Lia Primeira/ })).toContainText("(84) 3322-1100");
});

test("admin checks whether a purchase was paid", async ({ page }) => {
  await page.goto("/purchases");
  const row = page.getByRole("row", { name: /30\/11\/2026/ });
  await expect(row).toContainText("Paga");

  await row.getByRole("link").click();
  const payment = page.getByRole("region", { name: "Pagamento" });
  await expect(payment).toContainText("Conferido em 30/11/2026.");
  await payment.getByRole("button", { name: "Desfazer pagamento" }).click();
  await expect(payment).toContainText("Não checada");
  await expect(page.getByRole("button", { name: "Marcar como paga" })).toBeVisible();

  await page.goto("/purchases");
  await expect(page.getByRole("row", { name: /30\/11\/2026/ })).toContainText("Não checada");

  await page
    .getByRole("row", { name: /30\/11\/2026/ })
    .getByRole("link")
    .click();
  await page.getByRole("button", { name: "Marcar como paga" }).click();
  await expect(page.getByRole("region", { name: "Pagamento" })).toContainText("Paga");
});

test("admin filters the purchases still unpaid", async ({ page }) => {
  await page.goto("/purchases/new");
  await page.getByRole("textbox", { name: "Cliente" }).fill("Bia");
  await page.getByRole("list", { name: "Clientes encontrados" }).getByRole("button", { name: /Bia/ }).click();
  await page.getByRole("combobox", { name: "Produto 1" }).selectOption({ label: "Dindin Uva · R$ 3,00 · 1 carimbo" });
  await page.getByRole("spinbutton", { name: "Quantidade 1" }).fill("6");
  await page.getByRole("button", { name: "Registrar compra" }).click();
  await page.getByRole("link", { name: "Ver compras" }).click();

  const filters = page.getByRole("navigation", { name: "Filtrar por pagamento" });
  await filters.getByRole("link", { name: "Não pagas" }).click();
  await expect(page).toHaveURL(/\/purchases\?payment=unchecked$/);
  await expect(filters.getByRole("link", { name: "Não pagas" })).toHaveAttribute("aria-current", "page");
  const unpaid = page.getByRole("row", { name: /6× Dindin Uva/ });
  await expect(unpaid).toContainText("Não checada");
  await expect(page.getByRole("row", { name: /30\/11\/2026/ })).toHaveCount(0);

  await filters.getByRole("link", { name: "Pagas", exact: true }).click();
  await expect(page).toHaveURL(/\/purchases\?payment=paid$/);
  await expect(page.getByRole("row", { name: /30\/11\/2026/ })).toContainText("Paga");
  await expect(page.getByRole("row", { name: /6× Dindin Uva/ })).toHaveCount(0);

  await filters.getByRole("link", { name: "Todas" }).click();
  await expect(page).toHaveURL(/\/purchases$/);
  await expect(page.getByRole("row", { name: /6× Dindin Uva/ })).toBeVisible();
});

test("admin pages back to the oldest purchases", async ({ page }) => {
  await page.goto("/purchases");
  const pages = page.getByRole("navigation", { name: "Páginas de compras" });
  await expect(pages).toContainText("Página 1 de 2");
  await expect(page.getByRole("row", { name: /01\/01\/2025/ })).toHaveCount(0);

  await pages.getByRole("link", { name: "Próxima" }).click();
  await expect(page).toHaveURL(/\/purchases\?page=2$/);
  await expect(pages).toContainText("Página 2 de 2");
  await expect(page.getByRole("row", { name: /01\/01\/2025/ })).toBeVisible();

  await pages.getByRole("link", { name: "Anterior" }).click();
  await expect(page).toHaveURL(/\/purchases$/);

  await page.goto("/purchases?page=9");
  await expect(page).toHaveURL(/\/purchases\?page=2$/);
  await expect(pages).toContainText("Página 2 de 2");

  await page
    .getByRole("navigation", { name: "Filtrar por pagamento" })
    .getByRole("link", { name: "Pagas", exact: true })
    .click();
  await expect(page).toHaveURL(/\/purchases\?payment=paid$/);
  await expect(page.getByRole("row", { name: /30\/11\/2026/ })).toBeVisible();
});

test("admin finds the purchases of one day", async ({ page }) => {
  await page.goto("/purchases?page=2");
  const day = page.getByLabel("Dia", { exact: true });

  await day.fill("2025-01-15");
  await expect(page).toHaveURL(/\/purchases\?day=2025-01-15$/);
  await expect(page.getByRole("row", { name: /15\/01\/2025/ })).toBeVisible();
  await expect(page.getByRole("row")).toHaveCount(2);
  await expect(page.getByRole("navigation", { name: "Páginas de compras" })).toHaveCount(0);

  const filters = page.getByRole("navigation", { name: "Filtrar por pagamento" });
  await filters.getByRole("link", { name: "Pagas", exact: true }).click();
  await expect(page).toHaveURL(/\/purchases\?payment=paid&day=2025-01-15$/);
  await expect(page.getByRole("heading", { name: "Nenhuma compra paga em 15/01/2025" })).toBeVisible();

  await day.fill("2026-11-30");
  await expect(page.getByRole("row", { name: /30\/11\/2026/ })).toContainText("Paga");

  await page.getByRole("link", { name: "Limpar dia" }).click();
  await expect(page).toHaveURL(/\/purchases\?payment=paid$/);
  await expect(day).toHaveValue("");
});
