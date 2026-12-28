import { readFile } from 'node:fs/promises';
import { expect, test, type Page } from '@playwright/test';

async function signUp(page: Page) {
  await page.goto('/register');
  await page.getByLabel('Full name').fill('Asha Rao');
  await page.getByLabel('Email').fill(`asha-${crypto.randomUUID()}@example.com`);
  await page.getByLabel('Password').fill('long-enough');
  await page.getByRole('button', { name: 'Create account' }).click();
  await expect(page.getByRole('heading', { name: 'How are you today?' })).toBeVisible();
}

const openPage = (page: Page, name: string) => page.getByRole('navigation').getByRole('link', { name }).click();

test('check in, plan a task and work on it', async ({ page }) => {
  await signUp(page);
  await page.getByText('High', { exact: true }).click();
  await page.getByText('Okay', { exact: true }).click();
  await page.getByRole('button', { name: 'More: Sleep last night' }).click();
  await page.getByRole('button', { name: 'Save check-in' }).click();
  await expect(page.getByRole('heading', { name: 'You checked in today' })).toBeVisible();
  await expect(page.getByText('7.5 h')).toBeVisible();
  await expect(page.getByText('You have 1 check-in in the last 7 days.')).toBeVisible();

  await openPage(page, 'Plan');
  await page.getByLabel('What do you have to do?').fill('Lab report');
  await page.getByLabel('Course').fill('Physics');
  await page.getByLabel('Hours of work').fill('5');
  await page.getByRole('button', { name: 'Save task' }).click();
  const schedule = page.locator('section', { has: page.getByRole('heading', { name: 'Next 14 days' }) });
  await expect(schedule.getByText('Lab report').first()).toBeVisible();
  await page.getByRole('button', { name: '1 hour done' }).click();
  await expect(page.getByText('1 of 5 h')).toBeVisible();
  await page.getByRole('button', { name: 'Take back 1 hour of Lab report' }).click();
  await expect(page.getByText('0 of 5 h')).toBeVisible();

  await page.getByRole('button', { name: 'Edit Lab report' }).click();
  await page.getByLabel('Hours of work').fill('100');
  await page.getByRole('button', { name: 'Save task' }).click();
  await expect(page.getByRole('alert')).toContainText('does not fit before its deadline');
});

test('the demo shows trends, signals and campus averages', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('button', { name: 'Look around with demo data' }).click();
  await expect(page.getByText('This is a demo with invented data.')).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Take care of yourself' })).toBeVisible();
  await openPage(page, 'Trends');
  await expect(page.getByRole('heading', { name: /^Stress is/ })).toBeVisible();
  await expect(page.getByText(/^Tested on \d+ of your past days/)).toBeVisible();
  await page.getByRole('button', { name: '90 days' }).click();
  await page.getByText('Show the numbers').click();
  await expect(page.getByRole('row')).toHaveCount(91);
  await openPage(page, 'Campus');
  await expect(page.getByRole('heading', { name: 'Example campus (invented data)' })).toBeVisible();
});

test('choose a campus, take the data along and delete the account', async ({ page }) => {
  await signUp(page);
  await openPage(page, 'Settings');
  await page.getByLabel('Count my check-ins').check();
  await page.getByRole('button', { name: 'Save settings' }).click();
  await expect(page.getByRole('alert')).toContainText('Enter your campus');
  await page.getByLabel('Your campus').fill('Test College');
  await page.getByRole('button', { name: 'Save settings' }).click();
  await expect(page.getByText('Saved.')).toBeVisible();

  const waiting = page.waitForEvent('download');
  await page.getByRole('button', { name: 'Download my data' }).click();
  const data = JSON.parse(await readFile((await (await waiting).path())!, 'utf8'));
  expect(data.settings.campus).toBe('Test College');

  await page.getByRole('button', { name: 'Delete my account' }).click();
  await page.getByLabel('Your password').fill('long-enough');
  await page.getByRole('button', { name: 'Delete for good' }).click();
  await expect(page).toHaveURL(/\/(login)?$/);
});

test('pages are private', async ({ page }) => {
  await page.goto('/trends');
  await expect(page).toHaveURL(/\/login$/);
});
