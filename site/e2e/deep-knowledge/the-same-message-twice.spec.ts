import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('the same message twice shows what each delivery sent', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const last = page.locator('.delivery .points').last();

  await page.goto('/learn/events-and-caches/the-same-message-twice', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '10', exact: true }).check();
  await run.click();
  await expect(last).toHaveText('Ana: 20 points');
  await expectNoSidewaysScroll(page, 'save');

  await page.getByRole('radio', { name: 'inserts the id, on conflict do nothing' }).check();
  // The new consumer clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '10', exact: true }).check();
  await run.click();
  await expect(last).toHaveText('Ana: 10 points');
  await expectNoSidewaysScroll(page, 'insert');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
