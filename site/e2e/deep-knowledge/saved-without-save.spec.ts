import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('saved without save shows which transaction sends the update', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const transactions = page.locator('.transactions > li');
  const flushed = transactions.locator('.flushed code');

  await page.goto('/learn/persistence-context/saved-without-save', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '10', exact: true }).check();
  await run.click();
  await expect(transactions).toHaveCount(2);
  await expect(transactions.nth(1).locator('.flushed code')).toContainText('update product');
  await expect(page.locator('.price output')).toHaveText('8');
  await expectNoSidewaysScroll(page, 'read-only, open-in-view on');

  await page.getByRole('radio', { name: 'false' }).check();
  // The new setup clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '10', exact: true }).check();
  await run.click();
  await expect(flushed).toHaveCount(0);
  await expect(page.locator('.price output')).toHaveText('10');
  await expectNoSidewaysScroll(page, 'open-in-view off');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
