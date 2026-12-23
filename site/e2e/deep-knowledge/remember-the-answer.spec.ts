import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('remember the answer shows what the cache holds after a sale', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const stale = page.locator('.moments .stale');

  await page.goto('/learn/events-and-caches/remember-the-answer', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '8', exact: true }).check();
  await run.click();
  await expect(stale).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'at once');

  await page.getByRole('radio', { name: 'after the commit' }).check();
  // The new eviction clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '8', exact: true }).check();
  await run.click();
  await expect(stale).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'after the commit');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
