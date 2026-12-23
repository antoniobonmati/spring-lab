import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('every change can be run by keyboard, without overflow or console errors', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/schema/your-first-migration', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Your first migration');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  const column = page.getByRole('radio', { name: 'add a price column inside V1' });
  await expect(column).toBeChecked();
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  // What changed, then the prediction.
  await column.focus();
  await page.keyboard.press('Tab');
  await page.keyboard.press('Tab');
  await page.keyboard.press('ArrowLeft');
  await expect(page.getByRole('radio', { name: 'Does not start' })).toBeChecked();
  await expect(run).toBeEnabled();
  await page.keyboard.press('Tab');
  await expect(run).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(answer).toContainText('Right: it does not start.');
  await expect(what).toContainText('The application did not start.');
  await expectNoSidewaysScroll(page, 'column in V1');

  await column.focus();
  await page.keyboard.press('ArrowDown');
  await expect(answer).toBeEmpty();
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'Starts, same table' }).check();
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(answer).toContainText('In fact it does not start.');
  await expectNoSidewaysScroll(page, 'comment in V1');

  await page.getByRole('radio', { name: 'add the column in a new file, V2' }).check();
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'Starts, new column' }).check();
  await run.click();
  await expect(answer).toContainText('Right: it starts, with the new column.');
  await expect(what).toContainText('The application started.');
  await expect(what.getByRole('listitem').filter({ hasText: 'price' }).last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'new file');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
