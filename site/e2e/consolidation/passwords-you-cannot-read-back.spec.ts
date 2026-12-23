import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each way can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/security/passwords-you-cannot-read-back', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(
    'Passwords you cannot read back',
  );

  const what = page.getByRole('region', { name: 'What happened' });
  const rows = what.locator('.rows li');
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(rows.first()).toContainText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, ben } of [
    { name: 'the password, as typed', says: 'The same value.', ben: 'value 1' },
    { name: 'its SHA-256 hash', says: 'The same value.', ben: 'value 1' },
    { name: 'what Spring’s PasswordEncoder gives', says: 'Right:', ben: 'value 2' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new way clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'Two different values', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(rows.last()).toContainText(ben);
    await expect(what).toContainText('right password: 200');
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
