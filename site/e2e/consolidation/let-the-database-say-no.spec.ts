import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each application can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/schema/let-the-database-say-no', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Let the database say no');

  const what = page.getByRole('region', { name: 'What happened' });
  const accounts = what.getByRole('listitem');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what).toContainText('No rows yet.');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, rows, says, shows } of [
    { name: 'checks, then saves', rows: 2, says: 'Right: 2 accounts.', shows: '201 Created' },
    {
      name: 'does both in one @Transactional method',
      rows: 2,
      says: 'Right: 2 accounts.',
      shows: '201 Created',
    },
    { name: 'also has a UNIQUE column', rows: 1, says: 'You said 2.', shows: '500' },
    { name: 'has UNIQUE, and handles the refusal', rows: 1, says: 'You said 2.', shows: '409' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new application clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '2', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(accounts).toHaveCount(rows);
    await expect(what.getByRole('table')).toContainText(shows);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
