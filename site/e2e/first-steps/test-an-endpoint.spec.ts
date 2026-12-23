import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-tests/test-an-endpoint';

test('a test passes with nothing running, and only one of the title finds the mistake', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const summary = page.locator('app-test-run output');
  await expect(summary).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It fails: nobody answers' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it passes.');
  await expect(summary).toHaveText('Tests run: 1, Failures: 0');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Looks up the number as text' }).press('Space');
  await expect(summary).toHaveText('Tests run: 1, Failures: 0');
  await page.getByRole('radio', { name: 'The status and the title' }).press('Space');
  await expect(summary).toHaveText('Tests run: 1, Failures: 1');
  await expectNoSidewaysScroll(page, 'with a failure');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
