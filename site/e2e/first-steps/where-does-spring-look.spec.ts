import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-beans/where-does-spring-look';

test('Greeter next door stops the start, inside does not, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const starting = page.getByRole('region', { name: 'Starting' });
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(starting).toContainText('Not started yet');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It starts and answers' }).press('Space');
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it does not start.');
  await expect(starting).toContainText('required a bean of type');
  await expectNoSidewaysScroll(page, 'failed');

  await page.getByRole('radio', { name: 'In a folder next door' }).press('ArrowUp');
  await expect(page.getByRole('radio', { name: 'In a folder inside it' })).toBeChecked();
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'It starts and answers' }).press('Space');
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Right: it starts and answers.');
  await expect(starting).toContainText('Started');
  await expectNoSidewaysScroll(page, 'started');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
