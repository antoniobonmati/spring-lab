import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('each rename can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/best-practices/names-that-explain-themselves', {
    waitUntil: 'networkidle',
  });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Names that explain themselves');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { name, says, reply } of [
    { name: 'the class and the method', says: 'Right:', reply: 'Mug' },
    { name: 'the method’s parameter, q', says: 'You said 200.', reply: 'searchText' },
    { name: 'the parameter, and you write "q" in @RequestParam', says: 'Right:', reply: 'Mug' },
  ]) {
    await page.getByRole('radio', { name, exact: true }).check();
    // A new rename clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: '200', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('.reply')).toContainText(reply);
    await expectNoSidewaysScroll(page, name);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
