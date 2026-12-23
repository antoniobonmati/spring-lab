import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/settings/group-settings-in-a-record';

test('a typo leaves 0 until the record has rules, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const record = page.getByRole('region', { name: 'Your record' });
  await expect(record.locator('b')).toHaveText(['?', '?']);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It does not start' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it starts, with 0 books.');
  await expect(record.locator('b')).toHaveText(['Corner Books', '0']);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: '@Validated, with rules' }).press('Space');
  await expect(page.locator('.status')).toContainText('must be greater than or equal to 1');
  await page.getByRole('radio', { name: 'shop.max-books=five' }).press('Space');
  await expect(page.locator('.status')).toContainText('failed to convert');
  await expectNoSidewaysScroll(page, 'with the longest problem');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
