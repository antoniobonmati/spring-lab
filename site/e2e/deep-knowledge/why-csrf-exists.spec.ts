import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('why CSRF exists replays the forged transfer, unprotected and then refused', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const money = page.locator('.money b');

  await page.goto('/learn/security-in-depth/why-csrf-exists', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It is refused' }).check();
  await run.click();
  await expect(money).toHaveText('100 € → 50 €');
  await expectNoSidewaysScroll(page, 'the money gone');

  await page.getByRole('radio', { name: 'on, as Spring Security starts' }).check();
  // The new setting clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: 'It is refused' }).check();
  await run.click();
  await expect(money).toHaveText('100 € → 100 €');
  await expect(page.locator('.reply b')).toHaveText('403 Forbidden');
  await expectNoSidewaysScroll(page, 'the request refused');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
