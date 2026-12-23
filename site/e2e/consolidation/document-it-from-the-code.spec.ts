import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/api-design/document-it-from-the-code', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Document it from the code');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, chips } of [
    { name: 'throws ResponseStatusException', says: 'You said “Both”.', chips: 2 },
    { name: 'throws its own, with an @ExceptionHandler', says: 'Right:', chips: 4 },
    { name: 'also writes it in @ApiResponse', says: 'You said “Both”.', chips: 3 },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // New code clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'Both', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('li')).toHaveCount(chips);
    await expect(what).toContainText('GET /products/99 answers 404.');
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
