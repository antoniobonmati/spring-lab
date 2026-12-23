import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('what is wrapped around your bean shows the layers of both calls', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const idle = page.locator('.call .layer.idle');

  await page.goto('/learn/proxies/what-is-wrapped-around-your-bean', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '2', exact: true }).check();
  await run.click();
  await expect(page.locator('.call .layer')).toHaveCount(8);
  await expect(idle).toHaveCount(1);
  await expectNoSidewaysScroll(page, 'transaction outside');

  await page.getByRole('radio', { name: 'the cache 10, the transaction 20' }).check();
  // The new order clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(idle).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'cache outside');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
