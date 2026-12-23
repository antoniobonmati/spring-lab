import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-endpoints/filter-with-the-query';

test('a missing parameter is refused until it may be left out, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const status = page.locator('.request output');
  const returned = page.getByRole('region', { name: 'The books' }).getByText('returned');
  await expect(status).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'All three books' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 400.');
  await expect(status).toHaveText('400');
  await expect(returned).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'after the run');

  await page
    .getByRole('radio', { name: '@RequestParam(required = false) String author' })
    .press('Space');
  await expect(status).toHaveText('200');
  await expect(returned).toHaveCount(3);
  await page.getByRole('radio', { name: '/books?author=Austen' }).press('Space');
  await expect(returned).toHaveCount(2);

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
