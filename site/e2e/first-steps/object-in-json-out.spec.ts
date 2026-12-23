import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-endpoints/object-in-json-out';

test('the method shows up in the JSON until it is renamed, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '3', exact: true }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it has 4.');
  await expect(response.getByRole('listitem')).toHaveCount(4);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'longRead()' }).press('Space');
  await expect(response.getByRole('listitem')).toHaveCount(3);

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
