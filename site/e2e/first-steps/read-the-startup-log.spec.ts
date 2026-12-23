import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-application/read-the-startup-log';

test('read a line, predict and get the second log, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const first = page.getByRole('region', { name: 'First copy, still running' });
  const second = page.getByRole('region', { name: 'Second copy' });
  await expect(second).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'before the run');

  const started = first.getByRole('button', { name: 'Tomcat started on port 8080' });
  await started.press('Enter');
  await expect(started).toHaveAttribute('aria-expanded', 'true');
  await expect(first.locator('.meaning')).toContainText('Now the server listens');

  await page.getByRole('radio', { name: 'Both use port 8080' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');

  await expect(page.locator('.why h2')).toHaveText('Not quite: it stops with an error.');
  await expect(second).toContainText('Port 8080 was already in use.');
  await second.getByRole('button', { name: 'APPLICATION FAILED TO START' }).press('Enter');
  await expect(second.locator('.meaning')).toContainText('Action says what to try');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
