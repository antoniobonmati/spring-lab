import { expect, test } from '@playwright/test';

test('a fresh object every time shows the objects each way makes', async ({ page }) => {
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
  const drafts = page.locator('.write .draft');
  const returned = page.locator('.write output');

  await page.goto('/learn/beans/a-fresh-object-every-time', { waitUntil: 'networkidle' });
  expect(await overflow()).toBeLessThanOrEqual(0);

  for (const { way, objects, size } of [
    { way: 'proxyMode = TARGET_CLASS', objects: 6, size: '0' },
    { way: 'ObjectProvider<Draft>', objects: 2, size: '2' },
    { way: 'a @Lookup method', objects: 2, size: '2' },
  ]) {
    await page.getByRole('radio', { name: way, exact: true }).check();
    // A new way clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: size, exact: true }).check();
    await run.click();
    await expect(drafts).toHaveCount(objects);
    await expect(returned).toHaveText([size, size]);
    expect(await overflow(), way).toBeLessThanOrEqual(0);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  expect(await overflow(), 'solution').toBeLessThanOrEqual(0);
  expect(errors).toEqual([]);
});
