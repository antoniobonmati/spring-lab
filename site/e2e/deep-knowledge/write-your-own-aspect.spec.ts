import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('write your own aspect fills the table of pointcuts and places', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const radio = (group: string, name: string) =>
    page.getByRole('group', { name: group }).getByRole('radio', { name, exact: true });
  const question = 'You call place() and cancel(). How many calls does your aspect log?';

  await page.goto('/learn/proxies/write-your-own-aspect', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await radio(question, '0').check();
  await run.click();
  await expect(page.locator('tbody td.current')).toHaveText('0');
  await expectNoSidewaysScroll(page, '@annotation');

  await radio('Your pointcut', '@within(Logged)').check();
  // The new setup clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await radio(question, '2').check();
  await run.click();
  await expect(page.locator('.call[data-state="logged"]')).toHaveCount(2);
  await expect(page.locator('tbody td')).toHaveText(['?', '?', '0', '2', '?', '?']);
  await expectNoSidewaysScroll(page, '@within');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
