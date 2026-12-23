import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-endpoints/answer-a-get';

test('predict the POST, then send other requests, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const exchange = page.getByRole('region', { name: 'The exchange' });
  await expect(exchange.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '200: Hello!' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 405.');
  await expect(exchange.locator('output')).toHaveText('405');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'GET /hello', exact: true }).press('Space');
  await expect(exchange.locator('output')).toHaveText('200');
  await expect(exchange).toContainText('Hello!');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
