import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('find what is slow first shows which queries the service timer saw', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });

  await page.goto('/learn/performance/find-what-is-slow-first', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '6', exact: true }).check();
  await run.click();
  await expect(page.locator('.service li')).toHaveCount(1);
  await expect(page.locator('.json li')).toHaveCount(5);
  await expectNoSidewaysScroll(page, 'entities');

  await page.getByRole('radio', { name: 'records it fills itself' }).check();
  // The new service clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '6', exact: true }).check();
  await run.click();
  await expect(page.locator('.service li')).toHaveCount(6);
  await expectNoSidewaysScroll(page, 'records');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
