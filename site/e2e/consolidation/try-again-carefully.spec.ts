import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each shop can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/other-services/try-again-carefully', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Try again, carefully');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, taken } of [
    { name: 'just tries again', says: 'You said 1.', taken: '75 €' },
    { name: 'sends a random key with each try', says: 'You said 1.', taken: '75 €' },
    { name: 'sends a key made from the order', says: 'Right:', taken: '25 €' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new shop clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '1', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.total')).toContainText(taken);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
