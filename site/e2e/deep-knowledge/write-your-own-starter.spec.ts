import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('write your own starter shows the order of registration', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const radio = (group: string, name: string) =>
    page.getByRole('group', { name: group }).getByRole('radio', { name, exact: true });

  await page.goto('/learn/auto-configuration/write-your-own-starter', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await radio('What does GET /hello answer?', 'Bonjour').check();
  await run.click();
  await expect(page.locator('.status')).toContainText('Does not start');
  await expect(page.locator('.step')).toHaveCount(3);
  await expectNoSidewaysScroll(page, 'imported');

  await radio('The starter’s class arrives through', 'its AutoConfiguration.imports file').check();
  // The new setup clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await radio('What does GET /hello answer?', 'Bonjour').check();
  await run.click();
  await expect(page.locator('.status')).toContainText('/hello answers Bonjour');
  await expect(page.locator('.why')).toContainText('Right: Bonjour.');
  await expectNoSidewaysScroll(page, 'listed');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
