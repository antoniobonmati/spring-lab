import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('thousands of rows shows the calls each import made', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const calls = page.locator('.calls output');

  await page.goto('/learn/persistence-context/thousands-of-rows', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '100', exact: true }).check();
  await run.click();
  await expect(calls).toHaveText('5,000');
  await expectNoSidewaysScroll(page, 'identity');

  await page.getByRole('radio', { name: 'your own code' }).check();
  // The new ids clear the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '5100', exact: true }).check();
  await run.click();
  await expect(calls).toHaveText('5,100');
  await expect(page.locator('.sent li')).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'assigned ids');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
