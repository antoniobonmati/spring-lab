import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way of adding a line can be run, without overflow or console errors', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/relations/who-owns-the-relation', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Who owns the relation?');

  const what = page.getByRole('region', { name: 'What happened' });
  const rows = what.locator('tbody tr');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(rows).toHaveCount(3);
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, shows } of [
    {
      name: 'adds the line to the order’s list',
      says: 'You said “With its order”.',
      shows: 'null',
    },
    { name: 'sets the line’s order, and saves the line', says: 'Right:', shows: '1' },
    { name: 'calls order.addLine, which does both', says: 'Right:', shows: '1' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // New code clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'With its order', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(rows).toHaveCount(4);
    await expect(rows.last().getByRole('cell').last()).toHaveText(shows);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
