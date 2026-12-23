import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('beans that need each other shows both creation orders', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const ends = page.locator('.start .end');
  const radio = (group: string, name: string) =>
    page.getByRole('group', { name: group }).getByRole('radio', { name, exact: true });

  await page.goto('/learn/beans/beans-that-need-each-other', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await radio('Does the application start?', 'It starts').check();
  await run.click();
  await expect(ends).toHaveText(['Does not start', 'Starts']);
  await expect(page.locator('.why')).toContainText('it depends on which is created first');
  await expectNoSidewaysScroll(page, 'mixed');

  await radio('The two ask for each other', 'both in an @Autowired field').check();
  // The new setup clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await radio('Does the application start?', 'It starts').check();
  await run.click();
  await expect(ends).toHaveText(['Starts', 'Starts']);
  await expectNoSidewaysScroll(page, 'fields');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
