import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('run it later colours a hundred calls by what became of them', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const totals = page.locator('.totals b');

  await page.goto('/learn/concurrency/run-it-later', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '8', exact: true }).check();
  await run.click();
  await expect(totals).toHaveText(['8', '92', '0']);
  await expectNoSidewaysScroll(page, 'defaults');

  await page.getByRole('radio', { name: 'max-size=50 and queue-capacity=10' }).check();
  // The new setting clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '50', exact: true }).check();
  await run.click();
  await expect(totals).toHaveText(['50', '10', '40']);
  await expectNoSidewaysScroll(page, 'bounded');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
