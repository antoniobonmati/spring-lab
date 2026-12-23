import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way of starting can be seen, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/tests-you-trust/start-only-the-part-you-test', {
    waitUntil: 'networkidle',
  });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Start only the part you test');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It fails before the test runs', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText('Right:');
  const tests = page.locator('app-test-run output');
  await expect(tests).toHaveText('Tests run: 1, Failures: 1');
  await expectNoSidewaysScroll(page, 'the slice');

  for (const name of ['the whole application', 'the web part, with a stand-in']) {
    await page.getByRole('radio', { name: new RegExp(`^${name}`) }).check();
    await expect(tests).toHaveText('Tests run: 1, Failures: 0');
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
