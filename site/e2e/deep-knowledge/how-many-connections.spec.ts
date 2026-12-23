import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('how many connections shows who holds the pool', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const held = page.locator('.pool [data-held="true"]');

  await page.goto('/learn/performance/how-many-connections', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '2', exact: true }).check();
  await run.click();
  await expect(held).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'open in view');

  await page.getByRole('radio', { name: 'open-in-view off', exact: true }).check();
  // The new shop clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '2', exact: true }).check();
  await run.click();
  await expect(held).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'closed');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
