import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each exception can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/transactions/what-rolls-back', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('What rolls back?');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what).toContainText('Not run yet.');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, rows, outcome } of [
    {
      name: 'an IllegalStateException',
      says: 'You said “Saved”.',
      rows: 0,
      outcome: 'Rolled back. The client gets 500.',
    },
    {
      name: 'its own checked exception',
      says: 'Right: the order is saved.',
      rows: 1,
      outcome: 'Committed. The client gets 500.',
    },
    {
      name: 'the same one, named in rollbackFor',
      says: 'You said “Saved”.',
      rows: 0,
      outcome: 'Rolled back. The client gets 500.',
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new exception clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'Saved', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.orders li')).toHaveCount(rows);
    await expect(what).toContainText(outcome);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
