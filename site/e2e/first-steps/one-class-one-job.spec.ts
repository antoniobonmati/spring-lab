import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-application/one-class-one-job';

test('one class becomes two and the answer stays, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const classes = page.getByRole('region', { name: 'Your classes' });
  const response = page.getByRole('region', { name: 'The browser gets' }).locator('output');
  await expect(classes.getByRole('heading')).toHaveText(['HelloController']);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'An annotation' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');

  await expect(page.locator('.why h2')).toHaveText('Not quite: it needs nothing from Spring.');
  await expect(classes.getByRole('heading')).toHaveText(['HelloController', 'Greeter']);
  await expect(classes).toContainText('no annotation');
  await expect(response.last()).toHaveText((await response.first().textContent())!);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
