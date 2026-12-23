import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each search and rule can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/best-practices/what-may-call-what', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('What may call what?');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { search, rule, says } of [
    { search: 'uses the repository itself', rule: 'the web must not use the data', says: 'Right:' },
    {
      search: 'uses the repository itself',
      rule: 'only services may use the data',
      says: 'Right:',
    },
    {
      search: 'goes through a helper class',
      rule: 'the web must not use the data',
      says: 'You said “It fails”. It passes.',
    },
    {
      search: 'goes through a helper class',
      rule: 'only services may use the data',
      says: 'Right:',
    },
  ]) {
    await page.getByRole('radio', { name: search, exact: true }).check();
    await page.getByRole('radio', { name: rule, exact: true }).check();
    // A new choice clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'It fails', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what).toContainText('unfinished draft');
    await expectNoSidewaysScroll(page, `${search}, ${rule}`);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
