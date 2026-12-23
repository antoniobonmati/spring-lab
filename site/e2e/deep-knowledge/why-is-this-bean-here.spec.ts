import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('why is this bean here shows the conditions for each set of beans', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const templates = page.locator('.templates');

  await page.goto('/learn/auto-configuration/why-is-this-bean-here', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { yours, beans } of [
    { yours: 'two: orders and reports', beans: '0' },
    { yours: 'two, and orders is @Primary', beans: '1' },
    { yours: 'none', beans: '1' },
  ]) {
    await page.getByRole('radio', { name: yours, exact: true }).check();
    // A new setup clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: beans, exact: true }).check();
    await run.click();
    await expect(templates).toHaveText(beans);
    await expectNoSidewaysScroll(page, yours);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
