import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/validation/reject-an-empty-name';

test('the rule does nothing until @Valid, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const rule = page.getByRole('region', { name: 'The rule' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '400: bad request' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is “Welcome, !”');
  await expect(rule.locator('output')).toHaveText('not checked');
  await expect(response.locator('output')).toHaveText('200');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: '@Valid @RequestBody Guest guest' }).press('Space');
  await expect(rule.locator('output')).toHaveText('broken');
  await expect(response.locator('output')).toHaveText('400');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
