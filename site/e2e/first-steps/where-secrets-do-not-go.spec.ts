import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/settings/where-secrets-do-not-go';

test('the server’s variable beats the file, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const program = page.getByRole('region', { name: 'Your program' });
  await expect(program).toContainText('Not started yet');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'change-me, from the file' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: the variable’s key.');
  await expect(program).toContainText('Ready to take payments');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Has no line for the key' }).press('Space');
  await page.getByRole('radio', { name: 'No variable' }).press('Space');
  await expect(program).toContainText('Did not start');
  await expectNoSidewaysScroll(page, 'with the problem');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
