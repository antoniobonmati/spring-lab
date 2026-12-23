import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each method can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/security/only-the-owner-may-edit', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Only the owner may edit');

  const moments = page.getByRole('region', { name: 'What happened' }).locator('li');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(moments.nth(1)).toContainText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, ben } of [
    { name: 'asks only for a sign-in', says: 'You said 403.', ben: 'Ben was here' },
    { name: 'has @PreAuthorize', says: 'You said 403.', ben: 'Ben was here' },
    {
      name: 'has @PreAuthorize, and method security is on',
      says: 'Right: Ben gets 403.',
      ben: 'Call the dentist',
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new method clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '403', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(moments.nth(1)).toContainText(ben);
    await expect(moments.nth(2)).toContainText('at 9');
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
