import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('tell the others shows which listeners heard an event during startup', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const never = page.locator('.listeners [data-heard="false"]');

  await page.goto('/learn/events-and-caches/tell-the-others', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '2', exact: true }).check();
  await run.click();
  await expect(never).toContainText('PriceBoard');
  await expectNoSidewaysScroll(page, '@PostConstruct');

  await page.getByRole('radio', { name: 'an ApplicationRunner' }).check();
  // The new publisher clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '2', exact: true }).check();
  await run.click();
  await expect(never).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'runner');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
