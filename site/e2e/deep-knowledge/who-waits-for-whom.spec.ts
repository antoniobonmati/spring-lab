import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('who waits for whom fills the table one pair at a time', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const known = page.locator('td[data-outcome]');

  await page.goto('/learn/transactions-in-depth/who-waits-for-whom', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'it waits' }).check();
  await run.click();
  await expect(known).toHaveText(['it goes on']);
  await expectNoSidewaysScroll(page, 'an update');

  await page.getByRole('radio', { name: 'has selected the author for update' }).check();
  // The new pair clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'it waits' }).check();
  await run.click();
  await expect(known).toHaveText(['it goes on', 'it waits']);
  await expect(page.locator('.waited')).toContainText('ShareLock on transactionid');
  await expectNoSidewaysScroll(page, 'for update');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
