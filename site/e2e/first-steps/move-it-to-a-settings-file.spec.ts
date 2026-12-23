import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/settings/move-it-to-a-settings-file';

test('a saved file waits for the next start, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const timeline = page.getByRole('list', { name: 'What happens' });
  await expect(timeline.locator('output')).toHaveText(['Hello!', '?', '?']);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Good morning!' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: still Hello!');
  await expect(timeline.locator('output')).toHaveText(['Hello!', 'Hello!', 'Good morning!']);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Delete the line, then start it' }).press('Space');
  await expect(timeline).toContainText('Did not start');
  await expectNoSidewaysScroll(page, 'with the problem');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
