import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each place can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/relations/one-to-many', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('One to many');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what).toContainText('Not run yet.');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, shows } of [
    { name: 'a @Transactional service method', says: 'Right: 3.', shows: 'It gave 3.' },
    { name: 'the controller', says: 'Right: 3.', shows: 'It gave 3.' },
    {
      name: 'the controller, with open-in-view off',
      says: 'You said “3”. It threw an exception.',
      shows: 'LazyInitializationException',
    },
    {
      name: 'a task that runs at startup',
      says: 'You said “3”. It threw an exception.',
      shows: 'LazyInitializationException',
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new place clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '3', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what).toContainText(shows);
    await expect(what).toContainText('from orders');
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
