import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/status-codes/one-place-for-errors';

test('a catch-all takes Spring’s own exceptions, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const handlers = page.getByRole('region', { name: 'Who can handle it' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '405' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 500.');
  await expect(response.locator('output')).toHaveText('500');
  await expect(handlers.locator('li[data-catches]')).toContainText('anything(Exception)');
  await expectNoSidewaysScroll(page, 'after the run');

  await page
    .getByRole('radio', { name: 'And extends ResponseEntityExceptionHandler' })
    .press('Space');
  await expect(response.locator('output')).toHaveText('405');
  await expectNoSidewaysScroll(page, 'with the longest code');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
