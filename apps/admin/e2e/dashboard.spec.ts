import { expect, type Page, test } from "@playwright/test";

const admin = {
  email: process.env.E2E_ADMIN_EMAIL ?? "admin@store.test",
  password: process.env.E2E_ADMIN_PASSWORD ?? "admin-secret",
};

async function logIn(page: Page, email: string, password: string) {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Senha").fill(password);
  await page.getByRole("button", { name: "Entrar" }).click();
}

test("visitors are sent to the login page", async ({ page }) => {
  await page.goto("/");

  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole("heading", { level: 1, name: "Entrar no painel" })).toBeVisible();
});

test("admin logs in on the purchases, sees the panel and logs out", async ({ page }) => {
  await logIn(page, admin.email, admin.password);

  await expect(page).toHaveURL(/\/purchases$/);
  await page.goto("/");
  await expect(page).toHaveURL(/\/purchases$/);
  await expect(page.getByRole("heading", { level: 1, name: "Compras" })).toBeVisible();

  await page.getByRole("link", { name: "Painel" }).click();
  await expect(page).toHaveURL(/\/insights$/);
  await expect(page.getByRole("heading", { level: 1, name: "Painel", exact: true })).toBeVisible();
  await expect(page.getByRole("status")).toHaveText("API online");
  const menu = page.getByRole("navigation", { name: "Menu principal" });
  await expect(menu.getByTestId("admin-name")).toBeVisible();

  await page.getByRole("button", { name: "Sair" }).click();
  await expect(page).toHaveURL(/\/login$/);
  await page.goto("/");
  await expect(page).toHaveURL(/\/login$/);
});

test("wrong password shows a message", async ({ page }) => {
  await logIn(page, admin.email, "wrong-password");

  await expect(page.getByText("E-mail ou senha incorretos.")).toBeVisible();
});

test("customer accounts cannot enter", async ({ page }) => {
  test.skip(!!process.env.E2E_API_BASE_URL, "needs the mock API's customer account");

  await logIn(page, "ana@example.com", "secret123");

  await expect(page.getByText("Esta conta não tem acesso ao painel.")).toBeVisible();
});

test("a session the API rejects opens the login once and can log in again", async ({ page, context }) => {
  await page.goto("/login");
  await context.addCookies([{ name: "keepcard_admin_token", value: "rejected", url: page.url() }]);

  await page.goto("/purchases");
  await expect(page.getByRole("heading", { level: 1, name: "Entrar no painel" })).toBeVisible();
  await expect(page).toHaveURL(/\/login$/);
  expect((await context.cookies()).map((cookie) => cookie.name)).not.toContain("keepcard_admin_token");

  await logIn(page, admin.email, admin.password);
  await expect(page).toHaveURL(/\/purchases$/);
  await expect(page.getByTestId("admin-name")).toBeVisible();
});

test("a session rejected while moving through the panel opens the login", async ({ page, context }) => {
  await logIn(page, admin.email, admin.password);
  await expect(page.getByTestId("admin-name")).toBeVisible();
  await context.addCookies([{ name: "keepcard_admin_token", value: "rejected", url: page.url() }]);

  await page.getByRole("link", { name: "Produtos" }).click();

  await expect(page.getByRole("heading", { level: 1, name: "Entrar no painel" })).toBeVisible();
  await expect(page).toHaveURL(/\/login$/);
});

test("a session rejected while saving opens the login", async ({ page, context }) => {
  await logIn(page, admin.email, admin.password);
  await expect(page).toHaveURL(/\/purchases$/);
  await page.goto("/production");
  const save = page.getByRole("button", { name: /Salvar/ });
  await expect(save).toBeVisible();
  await context.addCookies([{ name: "keepcard_admin_token", value: "rejected", url: page.url() }]);

  await save.click();

  await expect(page.getByRole("heading", { level: 1, name: "Entrar no painel" })).toBeVisible();
  await expect(page).toHaveURL(/\/login$/);
});
