import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('which setting wins ranks the places for each setup', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const logged = page.locator('.logged output');

  await page.goto('/learn/auto-configuration/which-setting-wins', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { extra, winner, layers, value } of [
    { extra: 'nothing more', winner: 'plain file outside the jar', layers: 3, value: 'outside' },
    {
      extra: 'a GREETING environment variable',
      winner: 'GREETING variable',
      layers: 4,
      value: 'environment',
    },
    {
      extra: 'that variable and a --greeting argument',
      winner: '--greeting argument',
      layers: 5,
      value: 'command line',
    },
  ]) {
    await page.getByRole('radio', { name: extra, exact: true }).check();
    // A new setup clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: winner, exact: true }).check();
    await run.click();
    await expect(page.locator('.layer')).toHaveCount(layers);
    await expect(logged).toContainText(value);
    await expectNoSidewaysScroll(page, extra);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
