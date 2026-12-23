import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('born, used, destroyed replays each declaration', async ({ page }) => {
  const problems = consoleProblems(page);
  const destroyed = page.locator('.destroyed .call');
  const run = page.getByRole('button', { name: 'Run it' });

  await page.goto('/learn/beans/born-used-destroyed', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { declaration, answer, shows } of [
    { declaration: 'a @Bean method', answer: 'close()', shows: 'close()' },
    { declaration: '@Bean(destroyMethod = "")', answer: 'nothing', shows: 'nothing' },
    { declaration: '@Import(MailClient.class)', answer: 'nothing', shows: 'nothing' },
  ]) {
    await page.getByRole('radio', { name: declaration, exact: true }).check();
    // The new declaration clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: answer, exact: true }).check();
    await run.click();
    await expect(destroyed).toHaveText([shows]);
    await expect(page.locator('.why')).toContainText(`Right: ${answer}.`);
    await expectNoSidewaysScroll(page, declaration);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
