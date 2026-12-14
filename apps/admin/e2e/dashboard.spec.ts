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
