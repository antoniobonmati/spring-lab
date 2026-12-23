import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-database/save-your-first-row';

test('the table is empty after a restart, unless it lives in a file', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const second = page.getByRole('region', { name: 'The second start' });
  await expect(second.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'The list with Dune' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is an empty list.');
  await expect(second.locator('output')).toHaveText('[]');
  await expect(second).toContainText('no rows');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'In a file' }).press('Space');
  await expect(second.locator('output')).toContainText('"title":"Dune"');
  await expect(second.getByRole('cell', { name: 'Dune' })).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the file');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
