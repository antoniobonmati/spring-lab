import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/layers/where-does-the-rule-go';

test('a rule in one controller lets the other way in, and one in the service does not', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const rows = page.locator('app-db-table tbody tr');
  await expect(rows).toHaveCount(1);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Emma and Dune', exact: true }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: Emma is there twice.');
  await expect(rows).toHaveCount(3);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'BookService' }).press('Space');
  await expect(rows).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'with the service');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
