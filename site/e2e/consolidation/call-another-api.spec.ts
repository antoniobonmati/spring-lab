import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way of calling can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/other-services/call-another-api', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Call another API');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, threw } of [
    { name: 'with RestClient, and nothing more', says: 'You said 404.', threw: 'NotFound' },
    { name: 'through an interface it declares', says: 'You said 404.', threw: 'NotFound' },
    { name: 'with a rule for the warehouse’s 404', says: 'Right:', threw: 'ResponseStatus' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new way clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '404', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what).toContainText(threw);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
