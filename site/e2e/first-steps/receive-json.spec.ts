import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-endpoints/receive-json';

test('a misspelled name leaves a null, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const record = page.getByRole('region', { name: 'Your record' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '400: bad request' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: Got null, 474 pages.');
  await expect(record).toContainText('null');
  await expect(response.locator('output')).toHaveText('200');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Not declared as JSON' }).press('Space');
  await expect(response.locator('output')).toHaveText('415');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
