import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/layers/what-does-the-api-show';

test('a new field of the entity reaches strangers, unless a record chooses', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const response = page.getByRole('region', { name: 'What a stranger gets' });
  await expect(response.getByRole('listitem')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Its title and id, as before' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: they see Ana’s name too.');
  await expect(response.getByRole('listitem')).toHaveCount(3);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'A BookView' }).press('Space');
  await expect(response.getByRole('listitem')).toHaveCount(2);
  await expect(response.getByRole('list')).not.toContainText('lentTo');
  await expectNoSidewaysScroll(page, 'with the record');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
