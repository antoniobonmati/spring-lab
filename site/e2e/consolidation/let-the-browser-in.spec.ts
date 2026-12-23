import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each application can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/security/let-the-browser-in', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Let the browser in');

  const callers = page.getByRole('region', { name: 'What happened' }).locator('.caller');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(callers).toHaveCount(3);
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, shop } of [
    { name: 'says nothing about it', says: 'You said “The shop', shop: 'No orders' },
    { name: 'has @CrossOrigin on the controller', says: 'You said “The shop', shop: 'No orders' },
    { name: 'allows the shop in its security rules', says: 'Right:', shop: 'Gets the orders' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new application clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'The shop and the script', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(callers.first()).toContainText(shop);
    await expect(callers.last()).toContainText('Gets the orders');
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
