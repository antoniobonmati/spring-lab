import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('threads that cost little shares the requests out between the waits', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const counts = page.locator('.places b');

  await page.goto('/learn/concurrency/threads-that-cost-little', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '10', exact: true }).check();
  await run.click();
  await expect(counts).toHaveText(['10', '290', '0']);
  await expectNoSidewaysScroll(page, 'virtual threads and the database');

  await page.getByRole('radio', { name: 'calls another service' }).check();
  // The new setting clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'false: platform threads the default' }).check();
  await page.getByRole('radio', { name: '200', exact: true }).check();
  await run.click();
  await expect(counts).toHaveText(['200', '100']);
  await expectNoSidewaysScroll(page, 'platform threads and a service');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
