import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('loaded too late shows the two objects each comparison met', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const gives = page.locator('.gives output');

  await page.goto('/learn/persistence-context/loaded-too-late', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'true', exact: true }).check();
  await run.click();
  await expect(gives).toHaveText('false');
  await expect(page.locator('.behind')).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'signedIn.equals');

  await page.getByRole('radio', { name: 'owner.equals(signedIn)' }).check();
  // The new call clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'true', exact: true }).check();
  await run.click();
  await expect(gives).toHaveText('true');
  await expect(page.locator('.behind')).toBeVisible();

  await page.getByRole('radio', { name: 'after it has ended' }).check();
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'LazyInitializationException' }).check();
  await run.click();
  await expect(gives).toHaveText('LazyInitializationException');
  await expectNoSidewaysScroll(page, 'after the transaction');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
