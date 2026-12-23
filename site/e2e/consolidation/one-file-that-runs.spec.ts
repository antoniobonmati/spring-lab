import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way of running can be seen, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/ready-to-run/one-file-that-runs', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('One file that runs');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '500: the file cannot be read', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText('Right:');
  const reply = page.locator('.reply');
  await expect(reply).toContainText('500');
  await expectNoSidewaysScroll(page, 'getFile() from the jar');

  for (const { reading, from } of [
    { reading: 'getFile()', from: 'its folders, as in your editor' },
    { reading: 'getContentAsString()', from: 'its folders, as in your editor' },
    { reading: 'getContentAsString()', from: 'one jar: java -jar' },
  ]) {
    await page.getByRole('radio', { name: reading, exact: true }).check();
    await page.getByRole('radio', { name: from, exact: true }).check();
    await expect(reply).toContainText('200');
    await expectNoSidewaysScroll(page, `${reading}, ${from}`);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
