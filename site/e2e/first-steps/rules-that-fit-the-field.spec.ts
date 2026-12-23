import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/validation/rules-that-fit-the-field';

test('a missing value passes the rules until one requires it, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const fields = page.getByRole('region', { name: 'Each part and its rules' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '3', exact: true }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it breaks none.');
  await expect(fields.locator('output')).toHaveText(['passes', 'passes', 'passes']);
  await expect(response.locator('output')).toHaveText('200');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'With @NotBlank and @NotNull too' }).press('Space');
  await expect(response.locator('output')).toHaveText('400');
  await expect(fields).toContainText('must not be null');
  await expectNoSidewaysScroll(page, 'with the broken rules');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
