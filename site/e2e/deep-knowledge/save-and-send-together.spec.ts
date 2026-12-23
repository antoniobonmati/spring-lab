import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('save and send together shows what the warehouse got after a crash', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const got = page.locator('.life').last().locator('.queue li');

  await page.goto('/learn/events-and-caches/save-and-send-together', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(got).toHaveText(['nothing']);
  await expectNoSidewaysScroll(page, 'send');

  await page
    .getByRole('radio', { name: 'writes to an outbox; dies before marking the row sent' })
    .check();
  // The new shop clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(got).toHaveText(['coffee', 'coffee']);
  await expectNoSidewaysScroll(page, 'before mark');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
