import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each release can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/api-design/change-it-without-breaking-it', {
    waitUntil: 'networkidle',
  });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Change it without breaking it');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, old } of [
    { name: 'renames name to title', says: 'You said “The names”.', old: 'no name' },
    { name: 'keeps both, one for each version', says: 'You said “The names”.', old: 'Error 400' },
    { name: 'does that, and sets a default version', says: 'Right:', old: 'Mug' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new release clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'The names', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.phone').first()).toContainText(old);
    await expect(what.locator('.phone').last()).toContainText('Teapot');
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
