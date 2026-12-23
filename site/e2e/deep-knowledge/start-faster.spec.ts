import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('start faster shows what each way to start builds and costs', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const waiting = page.locator('.beans [data-built="false"]');

  await page.goto('/learn/performance/start-faster', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '0', exact: true }).check();
  await run.click();
  await expect(waiting).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'AOT');

  await page.getByRole('radio', { name: 'lazy initialization' }).check();
  // The new way clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '0', exact: true }).check();
  await run.click();
  await expect(waiting).toHaveCount(3);
  await expectNoSidewaysScroll(page, 'lazy');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
