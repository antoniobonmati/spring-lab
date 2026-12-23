import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each shop can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/other-services/set-a-limit-on-waiting', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Set a limit on waiting');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, silent } of [
    { name: 'sets no limit on the call', says: 'You said “At once”.', silent: 0 },
    { name: 'gives up after 1 second', says: 'You said “At once”.', silent: 3 },
    { name: 'sets no limit, but runs on virtual threads', says: 'Right:', silent: 1 },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new shop clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'At once', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.zone').first().locator('li')).toHaveCount(silent);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
