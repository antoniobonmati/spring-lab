import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('after the commit shows what was sent once the order was committed', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const never = page.locator('.steps .never');

  await page.goto('/learn/transactions-in-depth/after-the-commit', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(never).toBeVisible();
  await expect(page.locator('.notifications')).toHaveText('0');
  await expectNoSidewaysScroll(page, 'save');

  await page.getByRole('radio', { name: 'save(…) in REQUIRES_NEW' }).check();
  // The new listener clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(never).toHaveCount(0);
  await expect(page.locator('.notifications')).toHaveText('1');
  await expectNoSidewaysScroll(page, 'REQUIRES_NEW');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
