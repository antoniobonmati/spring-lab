import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-database/ask-with-a-method-name';

test('a mistake in a method name stops the start, and a good name finds rows', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const status = page.locator('.status');
  await expect(status).toHaveText('Not started yet');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It answers 500' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it does not start.');
  await expect(status).toContainText("No property 'titel' found");
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'findByTitleContaining' }).press('Space');
  await expect(status).toContainText('Dune, Dune Messiah');
  await expect(page.getByRole('cell', { name: 'Dune Messiah found' })).toBeVisible();
  await expectNoSidewaysScroll(page, 'with rows found');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
