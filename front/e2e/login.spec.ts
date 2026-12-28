import { expect, test } from '@playwright/test';

test('a user signs in and stays signed in after a reload', async ({ page }) => {
  await page.goto('/app-login');

  // Account from the demo data (back/src/main/resources/db/changelog/demo).
  await page.getByLabel('Email').fill('test5@test.com');
  await page.getByLabel('Password').fill('12345678');
  await page.getByRole('button', { name: 'Login' }).click();

  await expect(page).toHaveURL(/\/app-dashboard$/);
  await expect(page.getByRole('heading', { name: 'Dashboard', level: 1 })).toBeVisible();

  // At startup the app asks the API whether the session is still alive: this checks the jwt cookie.
  await page.reload();
  await expect(page).toHaveURL(/\/app-dashboard$/);
  await expect(page.getByRole('heading', { name: 'Dashboard', level: 1 })).toBeVisible();
});
