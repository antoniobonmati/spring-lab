import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('both sets of rules can be seen, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/tests-you-trust/test-who-may-enter', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Test who may enter');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It still passes', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText('Right:');
  const tests = page.locator('app-test-run output');
  await expect(tests).toHaveText('Tests run: 2, Failures: 1');
  await expectNoSidewaysScroll(page, 'without the line');

  await page.getByRole('radio', { name: 'with the admin line', exact: true }).check();
  await expect(tests).toHaveText('Tests run: 2, Failures: 0');
  await expectNoSidewaysScroll(page, 'with the line');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
