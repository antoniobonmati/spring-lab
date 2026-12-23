import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way of loading can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/relations/one-query-or-a-hundred', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('One query, or a hundred?');

  const what = page.getByRole('region', { name: 'What happened' });
  const statements = what.getByRole('listitem');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what).toContainText('? queries');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, shows, count } of [
    { name: 'findAll, the customer is LAZY', says: 'Right: 101 queries.', shows: 101, count: 2 },
    { name: 'findAll, the customer is EAGER', says: 'Right: 101 queries.', shows: 101, count: 2 },
    { name: 'LAZY, with a batch size of 100', says: 'You said 101.', shows: 2, count: 2 },
    { name: 'a query with join fetch', says: 'You said 101.', shows: 1, count: 1 },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new way of loading clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '101', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.queries i')).toHaveCount(shows);
    await expect(statements).toHaveCount(count);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
