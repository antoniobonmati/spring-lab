import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each container can be seen, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/ready-to-run/put-it-in-a-container', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Put it in a container');

  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '128 MB', exact: true }).check();
  await run.click();
  await expect(page.locator('.why[aria-live="polite"]')).toContainText('Right:');
  const heap = page.locator('.box .legend');

  for (const { line, memory, size } of [
    { line: 'java -jar', memory: '2 GB', size: '512 MB' },
    { line: 'MaxRAMPercentage=75', memory: '2 GB', size: '1536 MB' },
    { line: 'MaxRAMPercentage=75', memory: '512 MB', size: '384 MB' },
  ]) {
    await page.getByRole('radio', { name: new RegExp(`${line}$`) }).check();
    // The prediction has a "512 MB" of its own.
    await page.getByRole('group', { name: 'The container gets' }).getByLabel(memory).check();
    await expect(heap).toContainText(size);
    await expectNoSidewaysScroll(page, `${line}, ${memory}`);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
