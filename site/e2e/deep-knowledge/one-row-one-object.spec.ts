import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('one row, one object shows what the second read sent and returned', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const object = page.locator('.object output');

  await page.goto('/learn/persistence-context/one-row-one-object', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '12', exact: true }).check();
  await run.click();
  await expect(object).toHaveText('10');
  await expect(page.locator('.sent .nothing')).toBeVisible();
  await expectNoSidewaysScroll(page, 'findById');

  await page.getByRole('radio', { name: 'findByPrice(12)' }).check();
  // The new way clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '12', exact: true }).check();
  await run.click();
  await expect(object).toHaveText('10');
  await expect(page.locator('.sent code')).toContainText('price=?');
  await expectNoSidewaysScroll(page, 'findByPrice');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
