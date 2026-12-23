import { expect, test } from '@playwright/test';

test('two beans of one type shows which bean arrives, or why none does', async ({ page }) => {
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
  const gets = page.locator('.checkout output');
  const radio = (group: string, name: string) =>
    page.getByRole('group', { name: group }).getByRole('radio', { name, exact: true });

  await page.goto('/learn/beans/two-beans-of-one-type', { waitUntil: 'networkidle' });
  expect(await overflow()).toBeLessThanOrEqual(0);

  await radio('Which bean does Checkout get?', 'stripe').check();
  await run.click();
  await expect(gets).toHaveText('paypal');
  await expect(page.locator('.why')).toContainText('You said stripe. Checkout got paypal.');
  expect(await overflow(), 'primary').toBeLessThanOrEqual(0);

  await radio('@Primary on paypal', 'no').check();
  await radio('The constructor asks for', 'PaymentGateway gateway').check();
  // The new declarations clear the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await radio('Which bean does Checkout get?', 'It does not start').check();
  await run.click();
  await expect(gets).toHaveText('nothing');
  await expect(page.locator('.failure')).toContainText('expected single matching bean');
  expect(await overflow(), 'failure').toBeLessThanOrEqual(0);

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  expect(await overflow(), 'solution').toBeLessThanOrEqual(0);
  expect(errors).toEqual([]);
});
