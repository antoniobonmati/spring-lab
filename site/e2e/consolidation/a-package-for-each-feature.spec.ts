import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each layout can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/best-practices/a-package-for-each-feature', {
    waitUntil: 'networkidle',
  });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('A package for each feature');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, result } of [
    { name: 'by layer: controller, service, repository', says: 'You said', result: '90 €' },
    { name: 'by feature: orders, billing', says: 'You said', result: '90 €' },
    {
      name: 'by feature, and only the service of orders is public',
      says: 'You said',
      result: 'is not public',
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new layout clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '60 €', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.result')).toContainText(result);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
