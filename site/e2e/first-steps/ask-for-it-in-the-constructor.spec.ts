import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-beans/ask-for-it-in-the-constructor';

test('the order of the constructors shows on the run, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const turns = page.getByRole('region', { name: 'Who needs whom' }).locator('output');
  await expect(turns).toHaveText(['?', '?', '?']);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'HelloController' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');

  await expect(page.locator('.why h2')).toHaveText('Not quite: GuestList is first.');
  await expect(turns).toHaveText(['3', '2', '1']);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
