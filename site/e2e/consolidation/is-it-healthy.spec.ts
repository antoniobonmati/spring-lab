import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each readiness can be seen, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/ready-to-run/is-it-healthy', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Is it healthy?');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '200 UP', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText(
    'Right: 200 UP, by default.',
  );
  const readiness = page.locator('.probes li').nth(1);
  await expect(readiness).toContainText('200');

  for (const { checks, database, status } of [
    { checks: 'the database too', database: 'stopped', status: '503' },
    { checks: 'the database too', database: 'running', status: '200' },
    { checks: 'what Spring Boot checks by default', database: 'stopped', status: '200' },
  ]) {
    await page.getByRole('radio', { name: checks, exact: true }).check();
    await page.getByRole('radio', { name: database, exact: true }).check();
    await expect(readiness).toContainText(status);
    await expectNoSidewaysScroll(page, `${checks}, ${database}`);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
