import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('what a proxy cannot touch shows which object runs each method', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const got = page.locator('.got');

  await page.goto('/learn/proxies/what-a-proxy-cannot-touch', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { method, answer } of [
    { method: 'finalPrice() final, asks the Rates bean', answer: 'a NullPointerException' },
    { method: 'currency() returns the field', answer: 'EUR' },
    { method: 'finalCurrency() final, returns the field', answer: 'null' },
  ]) {
    await page.getByRole('radio', { name: method, exact: true }).check();
    // A new method clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: answer, exact: true }).check();
    await run.click();
    await expect(got).toHaveText(answer);
    await expect(page.locator('.object.ran')).toHaveCount(1);
    await expectNoSidewaysScroll(page, method);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
