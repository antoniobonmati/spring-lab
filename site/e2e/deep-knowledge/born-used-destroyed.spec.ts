import { expect, test } from '@playwright/test';

test('born, used, destroyed replays each declaration', async ({ page }) => {
  const errors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' || message.type() === 'warning') errors.push(message.text());
  });
  page.on('pageerror', (error) => errors.push(error.message));
  const overflow = () =>
    page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
  const destroyed = page.locator('.destroyed .call');
  const run = page.getByRole('button', { name: 'Run it' });

  await page.goto('/learn/beans/born-used-destroyed', { waitUntil: 'networkidle' });
  expect(await overflow()).toBeLessThanOrEqual(0);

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
    expect(await overflow(), declaration).toBeLessThanOrEqual(0);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  expect(await overflow(), 'solution').toBeLessThanOrEqual(0);
  expect(errors).toEqual([]);
});
