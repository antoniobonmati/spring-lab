import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-database/find-it-again';

test('a saved book cannot be found without an empty constructor', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '200, with Dune' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 500.');
  await expect(response.locator('output')).toHaveText('500');
  await expect(page.getByRole('region', { name: 'From the row to a Book' })).toContainText(
    'No default constructor',
  );
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Also an empty Book()' }).press('Space');
  await expect(response.locator('output')).toHaveText('200');
  await expect(response).toContainText('"title":"Dune"');
  await expectNoSidewaysScroll(page, 'with both constructors');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
