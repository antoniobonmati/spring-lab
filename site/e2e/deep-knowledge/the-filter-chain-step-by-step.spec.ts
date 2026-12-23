import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('the filter chain shows where a request stops', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const stopped = page.locator('.chain li[data-state="stopped"] code');

  await page.goto('/learn/security-in-depth/the-filter-chain-step-by-step', {
    waitUntil: 'networkidle',
  });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '200', exact: true }).check();
  await run.click();
  await expect(stopped).toHaveText('BasicAuthenticationFilter');
  await expectNoSidewaysScroll(page, 'wrong password');

  await page.getByRole('radio', { name: 'GET /orders, no password' }).check();
  // The new request clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '401', exact: true }).check();
  await run.click();
  await expect(stopped).toHaveText('AuthorizationFilter');
  await expectNoSidewaysScroll(page, 'closed address');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
