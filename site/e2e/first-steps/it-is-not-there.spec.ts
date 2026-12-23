import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/status-codes/it-is-not-there';

test('null is a 200 with no body, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '404: not found' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 200, with nothing.');
  await expect(response.locator('output')).toHaveText('200');
  await expect(response).toContainText('no body at all');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Throws ResponseStatusException' }).press('Space');
  await expect(response.locator('output')).toHaveText('404');
  await expect(response).toContainText('There is no book 99');
  await expectNoSidewaysScroll(page, 'with the sentence');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
