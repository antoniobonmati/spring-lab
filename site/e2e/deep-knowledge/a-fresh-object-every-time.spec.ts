import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('a fresh object every time shows the objects each way makes', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const drafts = page.locator('.write .draft');
  const returned = page.locator('.write output');

  await page.goto('/learn/beans/a-fresh-object-every-time', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { way, objects, size } of [
    { way: 'proxyMode = TARGET_CLASS', objects: 6, size: '0' },
    { way: 'ObjectProvider<Draft>', objects: 2, size: '2' },
    { way: 'a @Lookup method', objects: 2, size: '2' },
  ]) {
    await page.getByRole('radio', { name: way, exact: true }).check();
    // A new way clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: size, exact: true }).check();
    await run.click();
    await expect(drafts).toHaveCount(objects);
    await expect(returned).toHaveText([size, size]);
    await expectNoSidewaysScroll(page, way);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
