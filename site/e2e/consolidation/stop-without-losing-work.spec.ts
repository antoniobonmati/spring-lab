import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each kind of work can be seen, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/ready-to-run/stop-without-losing-work', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Stop without losing work');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'No: it is lost', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText('Right:');
  const events = page.locator('.events');
  await expect(events).toContainText('The receipt is never written');

  for (const { work, result } of [
    { work: 'with @Async', result: 'The receipt is written' },
    { work: 'in the request itself', result: 'Ana gets 200' },
    { work: 'in the request, stopping at once', result: 'Ana gets no answer' },
    { work: 'on Java’s shared pool', result: 'The receipt is never written' },
  ]) {
    await page.getByRole('radio', { name: new RegExp(`^${work}`) }).check();
    await expect(events).toContainText(result);
    await expectNoSidewaysScroll(page, work);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
