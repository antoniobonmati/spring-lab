import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('a transaction inside another shows each step on its connection', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const second = page.locator('.steps li[data-connection="2"]');

  await page.goto('/learn/transactions-in-depth/a-transaction-inside-another', {
    waitUntil: 'networkidle',
  });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'only the order' }).check();
  await run.click();
  await expect(page.locator('.caller')).toContainText('UnexpectedRollbackException');
  await expect(second).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'REQUIRED');

  await page.getByRole('radio', { name: 'REQUIRES_NEW' }).check();
  // The new add() clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'only the order' }).check();
  await run.click();
  await expect(second).toHaveCount(3);
  await expect(page.locator('.orders')).toHaveText('1');
  await expectNoSidewaysScroll(page, 'REQUIRES_NEW');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
