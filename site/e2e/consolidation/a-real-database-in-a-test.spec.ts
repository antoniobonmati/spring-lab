import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each database and import can be seen, without overflow or console errors', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/tests-you-trust/a-real-database-in-a-test', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('A real database in a test');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It passes too', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText('You said');
  const tests = page.locator('app-test-run output');
  await expectNoSidewaysScroll(page, 'PostgreSQL');

  for (const { database, writing, failures } of [
    { database: 'H2, in memory', writing: 'catches the duplicate', failures: 0 },
    { database: 'H2, in memory', writing: 'says ON CONFLICT DO NOTHING', failures: 1 },
    {
      database: 'PostgreSQL, in a container',
      writing: 'says ON CONFLICT DO NOTHING',
      failures: 0,
    },
    { database: 'PostgreSQL, in a container', writing: 'catches the duplicate', failures: 1 },
  ]) {
    await page.getByRole('radio', { name: database, exact: true }).check();
    await page.getByRole('radio', { name: writing, exact: true }).check();
    await expect(tests).toHaveText(`Tests run: 1, Failures: ${failures}`);
    await expectNoSidewaysScroll(page, `${writing} on ${database}`);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
