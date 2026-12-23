import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('what a token proves stamps each token with the recorded answer', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const stamp = page.locator('.stamp');

  await page.goto('/learn/security-in-depth/what-a-token-proves', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Refused', exact: true }).check();
  await run.click();
  await expect(stamp).toHaveText('200 Accepted');
  await expectNoSidewaysScroll(page, 'expired a moment ago');

  await page.getByRole('radio', { name: 'one issued for the payroll API' }).check();
  // The new token clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'the keys, the issuer and the audience' }).check();
  await page.getByRole('radio', { name: 'Refused', exact: true }).check();
  await run.click();
  await expect(stamp).toContainText('The aud claim is not valid');
  await expectNoSidewaysScroll(page, 'another audience');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
