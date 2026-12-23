import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each path can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/transactions/where-does-it-begin', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Where does it begin?');

  const what = page.getByRole('region', { name: 'What happened' });
  const inside = what.locator('.transaction .call');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what.locator('.call')).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, covered, rows } of [
    { name: 'is @Transactional and saves', says: 'Right:', covered: 2, rows: 0 },
    {
      name: 'calls a @Transactional enrol of its own class',
      says: 'No transaction began.',
      covered: 0,
      rows: 1,
    },
    { name: 'is @Transactional too, then calls it', says: 'Right:', covered: 3, rows: 0 },
    {
      name: 'calls a @Transactional enrol of another bean',
      says: 'began at enrol.',
      covered: 2,
      rows: 0,
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new path clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'At signUp', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says, { ignoreCase: true });
    await expect(inside).toHaveCount(covered);
    await expect(what.locator('.rows li')).toHaveCount(rows);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
