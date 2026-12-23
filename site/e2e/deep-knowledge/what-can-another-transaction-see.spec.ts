import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('what can another transaction see shows each read beside what is committed', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const old = page.locator('tbody td.old');

  await page.goto('/learn/transactions-in-depth/what-can-another-transaction-see', {
    waitUntil: 'networkidle',
  });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '10, then 12' }).check();
  await run.click();
  await expect(page.locator('tbody tr')).toHaveCount(6);
  await expect(old).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'default');

  await page.getByRole('radio', { name: 'REPEATABLE_READ' }).check();
  // The new level clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '10, then 10' }).check();
  await run.click();
  await expect(old).toHaveText('10');
  await expectNoSidewaysScroll(page, 'repeatable read');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
