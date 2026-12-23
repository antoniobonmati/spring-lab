import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each application can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/transactions/two-people-edit-the-same-row', {
    waitUntil: 'networkidle',
  });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Two people edit the same row');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what).toContainText('Gets: ?');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, ben, price } of [
    { name: 'has no @Version', says: 'You said 12.', ben: '200 OK', price: '10' },
    { name: 'has @Version on the entity', says: 'You said 12.', ben: '200 OK', price: '10' },
    {
      name: 'has @Version, and saves the form’s version',
      says: 'Right: the price is 12.',
      ben: '409 Conflict',
      price: '12',
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new application clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '12', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.person').last()).toContainText(`Gets: ${ben}`);
    await expect(what.locator('tbody td').nth(1)).toHaveText(price);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
