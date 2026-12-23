import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each migration can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/schema/change-a-table-that-has-data', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Change a table that has data');

  const what = page.getByRole('region', { name: 'What happened' });
  const production = what.locator('.production');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(production).toContainText('Not started yet.');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, shows, says } of [
    { name: 'only NOT NULL', shows: 'did not start', says: 'Right: production does not start.' },
    { name: 'NOT NULL, with a default', shows: 'unknown', says: 'In fact production starts' },
    { name: 'add, fill, then require', shows: 'ES', says: 'In fact production starts' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new migration clears the last prediction: wait for that before making the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'Does not start' }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(production).toContainText(shows);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
