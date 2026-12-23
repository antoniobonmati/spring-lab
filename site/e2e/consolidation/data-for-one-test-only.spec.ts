import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way of keeping data apart can be seen, without overflow or console errors', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/tests-you-trust/data-for-one-test-only', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Data for one test only');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It fails: the book is still there', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText('Right,');
  const tests = page.locator('app-test-run output');

  for (const { name, failures } of [
    { name: 'does nothing', failures: 1 },
    { name: 'rolls back, and calls the repository', failures: 0 },
    { name: 'empties the table before each test', failures: 0 },
    { name: 'rolls back, and sends a real request', failures: 1 },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    await expect(tests).toHaveText(`Tests run: 2, Failures: ${failures}`);
    await expectNoSidewaysScroll(page, name);
  }
  await page.getByRole('radio', { name: 'the test that counts', exact: true }).check();
  await expect(tests).toHaveText('Tests run: 2, Failures: 0');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
