import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each controller can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/best-practices/log-what-helps', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Log what helps');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, log } of [
    {
      name: 'catches the failure and logs its message',
      says: 'You said 2.',
      log: 'Payment not accepted',
    },
    {
      name: 'catches it and logs the order and the exception',
      says: 'You said 2.',
      log: 'Caused by',
    },
    { name: 'catches nothing', says: 'Right:', log: 'card expired' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new controller clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '2', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.log')).toContainText(log);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
