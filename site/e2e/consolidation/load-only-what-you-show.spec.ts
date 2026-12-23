import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way of listing can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/relations/load-only-what-you-show', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Load only what you show');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what).toContainText('Coffee at home');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, shows } of [
    {
      name: 'a method that returns entities',
      says: 'You said “Only the titles”.',
      shows: '30,000 characters',
    },
    {
      name: 'the same, with the body marked LAZY',
      says: 'You said “Only the titles”.',
      shows: '30,000 characters',
    },
    { name: 'a method that returns a record', says: 'Right:', shows: 'not read' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new way of listing clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'Only the titles', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what).toContainText(shows);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
