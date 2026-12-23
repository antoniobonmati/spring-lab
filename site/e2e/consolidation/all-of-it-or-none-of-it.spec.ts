import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each method can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/transactions/all-of-it-or-none-of-it', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('All of it, or none of it');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what).toContainText('In both accounts: 150');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, total, status } of [
    { name: 'has no @Transactional', says: 'You said 100.', total: 120, status: 500 },
    { name: 'is @Transactional', says: 'Right: Ana has 100.', total: 150, status: 500 },
    {
      name: 'is @Transactional, and catches the exception',
      says: 'You said 100.',
      total: 120,
      status: 200,
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new method clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '100', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what).toContainText(`In both accounts: ${total}`);
    await expect(what).toContainText(`The client gets ${status}`);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
