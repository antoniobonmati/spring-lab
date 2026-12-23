import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('it ran twice fills the inbox with what the two copies sent', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const reports = page.locator('.inbox li');

  await page.goto('/learn/concurrency/it-ran-twice', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(reports).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'a lock and a late copy');

  await page.getByRole('radio', { name: 'writes a row for today' }).check();
  // The new setting clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(reports).toHaveText(['Nightly report, from copy A']);
  await expectNoSidewaysScroll(page, 'a claim');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
