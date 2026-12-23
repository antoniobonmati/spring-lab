import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('both namings can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/api-design/names-for-resources', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Names for resources');

  const requests = page.getByRole('region', { name: 'What happened' }).locator('li');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(requests.first()).toContainText('Order 7: ?');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, deleted, put } of [
    { name: 'an action: /deleteOrder', says: 'You said 1.', deleted: 4, put: 'Answer: 200' },
    { name: 'a thing: /orders/7', says: 'Right: only 1', deleted: 1, put: 'Allow: DELETE, GET' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new naming clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '1', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(requests.filter({ hasText: 'Order 7: deleted' })).toHaveCount(deleted);
    await expect(requests.nth(2)).toContainText(put);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
