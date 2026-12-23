import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each application can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/security/every-request-passes-a-filter', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Every request passes a filter');

  const requests = page.getByRole('region', { name: 'What happened' }).locator('.requests > li');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(requests.nth(1)).toContainText('Answer: ?');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, status } of [
    { name: 'only the security starter', says: 'You said 404.', status: 401 },
    { name: 'rules that open the products', says: 'You said 404.', status: 401 },
    { name: 'rules that open the error page too', says: 'Right: it answers 404.', status: 404 },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new application clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '404', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(requests.nth(1)).toContainText(`Answer: ${status}`);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
