import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each event can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/security/sign-in-with-a-session', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Sign in with a session');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what.locator('.steps li').last()).toContainText('→ ?');
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, memory, last } of [
    { name: 'nothing happens', says: 'Right:', memory: 'One session', last: '→ 200 ana' },
    {
      name: 'Ana signs out',
      says: 'You said “Her name”.',
      memory: 'No sessions',
      last: '→ 302 to /login',
    },
    {
      name: 'the application is restarted',
      says: 'You said “Her name”.',
      memory: 'No sessions',
      last: '→ 302 to /login',
    },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new event clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'Her name', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.memory')).toContainText(memory);
    await expect(what.locator('.steps li').last()).toContainText(last);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
