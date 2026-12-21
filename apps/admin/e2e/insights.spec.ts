import { expect, type Page, test } from "@playwright/test";

async function openPanel(page: Page, query: string) {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill(process.env.E2E_ADMIN_EMAIL ?? "admin@store.test");
  await page.getByLabel("Senha").fill(process.env.E2E_ADMIN_PASSWORD ?? "admin-secret");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Compras" })).toBeVisible();
  await page.goto(`/insights${query}`);
}

test.describe("sales panel", () => {
  test.skip(!!process.env.E2E_API_BASE_URL, "needs the mock API's purchases");

  test("admin reads a month and switches to money", async ({ page }) => {
    await openPanel(page, "?month=2026-11");

    await expect(page.getByText("Novembro 2026")).toBeVisible();
    await expect(page.getByLabel("Resumo do mês")).toContainText("R$ 24,00");
    await expect(page.getByLabel("Resumo do mês")).toContainText("8 dindins");
    const production = page.getByLabel("Resumo da produção");
    await expect(production).toContainText("Dindins produzidos40custo de R$ 69,00 em 1 lote");
    await expect(production).toContainText("Estoque no fim do mês32 dindinsR$ 57,60 parados");
    await expect(production).toContainText("Brindes0 dindinsNenhum brinde resgatado no mês");
    await expect(production).toContainText(
      "Lucro brutoR$ 9,60faturamento − R$ 14,40 de custo do vendido − R$ 0,00 de brindes",
    );
    const bar = page.getByRole("button", { name: "30/11 · segunda: 8 dindins · R$ 24,00. Dindin Uva: 8" });
    await bar.hover();
    await expect(page.getByTestId("day-details")).toContainText("30/11 · segunda");
    await expect(page.getByTestId("day-details")).toContainText("Dindin Uva");

    const made = page.getByRole("button", { name: /^Produção de 20\/11 · sexta: 40 dindins/u });
    await made.hover();
    await expect(page.getByTestId("day-details")).toContainText("Produzido · 40 dindins · custo R$ 69,00");
    await expect(page.getByTestId("day-details")).toContainText("Estoque no fim do dia: 40 dindins");

    await page.getByRole("button", { name: "R$", exact: true }).click();
    await expect(page).toHaveURL(/month=2026-11&unit=revenue$/);
    await page.reload();
    await expect(page.getByRole("button", { name: "R$", exact: true })).toHaveAttribute("aria-pressed", "true");
  });

  test("admin filters the panel by flavour", async ({ page }) => {
    await openPanel(page, "?month=2026-11");
    const filter = page.getByRole("group", { name: "Sabores" });
    const production = page.getByLabel("Resumo da produção");

    await filter.getByRole("button", { name: "Dindin Uva", exact: true }).click();
    await expect(page).toHaveURL(/month=2026-11&unit=quantity&products=p-1$/);
    await expect(filter.getByRole("button", { name: "Dindin Uva", exact: true })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    await expect(page.getByLabel("Resumo do mês")).toContainText("8 dindins");
    await expect(production).toContainText("Dindins produzidos30custo de R$ 54,00 em 1 lote");
    await expect(production).toContainText("Estoque no fim do mês22 dindinsR$ 39,60 parados");
    await expect(page.getByRole("rowheader", { name: /^1\. Dindin Uva\s*, no filtro$/u })).toBeVisible();

    await filter.getByRole("button", { name: "Dindin Morango", exact: true }).click();
    await filter.getByRole("button", { name: "Dindin Uva", exact: true }).click();
    await expect(page).toHaveURL(/products=p-2$/);
    await expect(page.getByRole("heading", { name: "Nenhuma venda destes sabores em novembro" })).toBeVisible();
    await expect(production).toContainText("Dindins produzidos10custo de R$ 15,00 em 1 lote");

    await page.reload();
    await expect(filter.getByRole("button", { name: "Dindin Morango", exact: true })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    await filter.getByRole("button", { name: "Todos" }).click();
    await expect(page).toHaveURL(/month=2026-11&unit=quantity$/);
    await expect(production).toContainText("Dindins produzidos40custo de R$ 69,00 em 1 lote");
  });

  test("admin moves between months", async ({ page }) => {
    await openPanel(page, "?month=2026-11");

    await page.getByRole("link", { name: "Mês anterior" }).click();
    await expect(page.getByRole("heading", { name: "Nenhuma venda em outubro" })).toBeVisible();
    await page.getByRole("link", { name: "Próximo mês" }).click();
    await expect(page.getByRole("heading", { name: "Vendas por dia" })).toBeVisible();
  });

  test("the panel fits a phone", async ({ page }) => {
    await page.setViewportSize({ width: 375, height: 800 });
    await openPanel(page, "?month=2026-11");

    await page.getByRole("button", { name: /^30\/11/u }).click();
    await expect(page.getByTestId("day-details")).toContainText("8 dindins · R$ 24,00");
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(375);
  });
});
