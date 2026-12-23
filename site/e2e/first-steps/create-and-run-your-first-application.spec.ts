import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-application/create-and-run-your-first-application';

test('predict, run and choose where to write the answer, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');
  const browser = page.getByRole('region', { name: 'Your browser' });

  await page.getByRole('radio', { name: 'A welcome page' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: you see an error page.');
  await expect(browser).toContainText('Whitelabel Error Page');
  await expect(browser.locator('output')).toHaveText('404');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('button', { name: 'A new Java class' }).press('Enter');
  await expect(browser).toContainText('localhost:8080/hello');
  await expect(browser).toContainText('Hello!');
  await expect(browser.locator('output')).toHaveText('200');
  await expect(page.getByRole('region', { name: 'Your project' })).toContainText(
    'HelloController.java',
  );

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');

  await page.reload();
  const lessons = page.getByRole('navigation', { name: 'Lessons in Your first application' });
  await expect(lessons.getByText('Done', { exact: true })).toBeVisible();
  expect(problems).toEqual([]);
});
