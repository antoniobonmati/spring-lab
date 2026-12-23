import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-tests/test-a-plain-class';

test('two tests pass on wrong code, and a third one finds it', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const summary = page.locator('app-test-run output');
  await expect(summary).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'One fails' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: both pass.');
  await expect(summary).toHaveText('Tests run: 2, Failures: 0');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: '3, 14 and 20 days' }).press('Space');
  await expect(summary).toHaveText('Tests run: 3, Failures: 1');
  await expectNoSidewaysScroll(page, 'with a failure');
  await page.getByRole('radio', { name: 'days > 14' }).press('Space');
  await expect(summary).toHaveText('Tests run: 3, Failures: 0');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
