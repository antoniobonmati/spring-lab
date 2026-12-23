import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/settings/one-profile-for-each-place';

test('a profile adds to the first file, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const program = page.getByRole('region', { name: 'What the program has' });
  await expect(program.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'null takes real money' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: Corner Books takes real money.');
  await expect(program.locator('output')).toHaveText('Corner Books takes real money');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: '--spring.profiles.active=prd' }).press('Space');
  await expect(program.locator('output')).toHaveText('Corner Books takes test money');
  await expect(page.getByRole('region', { name: 'application-prd.properties' })).toContainText(
    'There is no such file.',
  );
  await expectNoSidewaysScroll(page, 'with the misspelled profile');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
