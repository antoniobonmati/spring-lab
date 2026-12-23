import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-beans/why-not-just-use-new';

test('the controllers that ask stay untouched, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const asking = page.getByRole('region', { name: 'Controllers that ask' }).locator('output');
  const making = page.getByRole('region', { name: 'Controllers that use new' }).locator('output');
  await expect(asking).toHaveText(['edited', '?', '?']);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Both' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');

  await expect(page.locator('.why h2')).toHaveText('Not quite: none of them.');
  await expect(asking).toHaveText(['edited', 'untouched', 'untouched']);
  await expect(making).toHaveText(['edited', 'edited', 'edited']);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
