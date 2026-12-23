import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('one bean, many threads replays two threads in two lanes', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const told = page.locator('.told');

  await page.goto('/learn/concurrency/one-bean-many-threads', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(told).toHaveText(['Ana is told: yes', 'Ben is told: yes', 'Tickets sold: 2']);
  await expectNoSidewaysScroll(page, 'synchronized');

  await page.getByRole('radio', { name: 'synchronized, with the transaction inside it' }).check();
  // The new way clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(told).toHaveText(['Ana is told: yes', 'Ben is told: no', 'Tickets sold: 1']);
  await expect(page.locator('.steps li.waits')).toContainText('waits to enter book()');
  await expectNoSidewaysScroll(page, 'lock around');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
