import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/validation/say-what-was-wrong';

test('the fields are named only by a handler, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const wrong = page.getByRole('list', { name: 'What is wrong' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Both' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it names neither.');
  await expect(wrong.locator('b')).toHaveText(['not named', 'not named']);
  await expect(response.locator('output')).toHaveText('400');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'A handler of its own' }).press('Space');
  await expect(wrong.locator('b')).toHaveText(['named', 'named']);
  await expect(response).toContainText('must not be blank');
  await expectNoSidewaysScroll(page, 'with the handler');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
