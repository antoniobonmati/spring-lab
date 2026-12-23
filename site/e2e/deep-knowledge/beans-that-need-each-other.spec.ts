import { expect, test } from '@playwright/test';

test('beans that need each other shows both creation orders', async ({ page }) => {
  const errors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' || message.type() === 'warning') errors.push(message.text());
  });
  page.on('pageerror', (error) => errors.push(error.message));
  const overflow = () =>
    page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
  const run = page.getByRole('button', { name: 'Run it' });
  const ends = page.locator('.start .end');
  const radio = (group: string, name: string) =>
    page.getByRole('group', { name: group }).getByRole('radio', { name, exact: true });

  await page.goto('/learn/beans/beans-that-need-each-other', { waitUntil: 'networkidle' });
  expect(await overflow()).toBeLessThanOrEqual(0);

  await radio('Does the application start?', 'It starts').check();
  await run.click();
  await expect(ends).toHaveText(['Does not start', 'Starts']);
  await expect(page.locator('.why')).toContainText('it depends on which is created first');
  expect(await overflow(), 'mixed').toBeLessThanOrEqual(0);

  await radio('The two ask for each other', 'both in an @Autowired field').check();
  // The new setup clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await radio('Does the application start?', 'It starts').check();
  await run.click();
  await expect(ends).toHaveText(['Starts', 'Starts']);
  expect(await overflow(), 'fields').toBeLessThanOrEqual(0);

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  expect(await overflow(), 'solution').toBeLessThanOrEqual(0);
  expect(errors).toEqual([]);
});
