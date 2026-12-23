import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('follow one request shows the traces two services record', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });

  await page.goto('/learn/performance/follow-one-request', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(page.locator('.trace')).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'create');

  await page.getByRole('radio', { name: 'the injected RestClient.Builder', exact: true }).check();
  // The new client clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(page.locator('.trace')).toHaveCount(1);
  await expectNoSidewaysScroll(page, 'builder');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
