import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-tests/test-with-a-fake';

test('a mock that was told nothing counts 0, and a test of the decision passes', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const summary = page.locator('app-test-run output');
  await expect(summary).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '1', exact: true }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 0.');
  await expect(summary).toHaveText('Tests run: 1, Failures: 1');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Tells the mock Emma is there' }).press('Space');
  await expect(summary).toHaveText('Tests run: 1, Failures: 0');
  await expectNoSidewaysScroll(page, 'with a told mock');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
