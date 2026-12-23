import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-endpoints/a-value-from-the-path';

test('a word in the slot is refused, a number is not, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Book number 0' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 400.');
  await expect(response.locator('output')).toHaveText('400');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: '/books/42' }).press('Space');
  await expect(response).toContainText('Book number 42');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
