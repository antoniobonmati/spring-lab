import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('sign in with somebody else follows the browser between the two servers', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const remembers = page.locator('.remembers li');

  await page.goto('/learn/security-in-depth/sign-in-with-somebody-else', {
    waitUntil: 'networkidle',
  });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Yes, she is asked' }).check();
  await run.click();
  await expect(remembers).toHaveText([
    'The shop: forgot her',
    'The sign-in server: still knows her',
  ]);
  await expectNoSidewaysScroll(page, 'the default sign-out');

  await page.getByRole('radio', { name: 'also sends her to the sign-in server' }).check();
  // The new way clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'Yes, she is asked' }).check();
  await run.click();
  await expect(remembers).toHaveText(['The shop: forgot her', 'The sign-in server: forgot her']);
  await expectNoSidewaysScroll(page, 'signed out everywhere');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
