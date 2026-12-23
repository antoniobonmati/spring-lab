import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-database/change-it-delete-it';

test('saving a new book adds a row, and saving the found one changes it', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const after = page.getByRole('region', { name: 'After' });
  await expect(after.getByRole('cell')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'One book, renamed' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it holds two books.');
  await expect(after.locator('tbody tr')).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'The book it found' }).press('Space');
  await expect(after.locator('tbody tr')).toHaveCount(1);
  await page.getByRole('radio', { name: 'DELETE /books/99' }).press('Space');
  await expect(page.getByRole('list', { name: 'The requests' })).toContainText('204');
  await expect(after.locator('tbody tr')).toHaveCount(1);
  await expectNoSidewaysScroll(page, 'after the delete');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
