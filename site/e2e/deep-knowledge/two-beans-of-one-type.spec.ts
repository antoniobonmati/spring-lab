import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('two beans of one type shows which bean arrives, or why none does', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const gets = page.locator('.checkout output');
  const radio = (group: string, name: string) =>
    page.getByRole('group', { name: group }).getByRole('radio', { name, exact: true });

  await page.goto('/learn/beans/two-beans-of-one-type', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  await radio('Which bean does Checkout get?', 'stripe').check();
  await run.click();
  await expect(gets).toHaveText('paypal');
  await expect(page.locator('.why')).toContainText('You said stripe. Checkout got paypal.');
  await expectNoSidewaysScroll(page, 'primary');

  await radio('@Primary on paypal', 'no').check();
  await radio('The constructor asks for', 'PaymentGateway gateway').check();
  // The new declarations clear the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await radio('Which bean does Checkout get?', 'It does not start').check();
  await run.click();
  await expect(gets).toHaveText('nothing');
  await expect(page.locator('.failure')).toContainText('expected single matching bean');
  await expectNoSidewaysScroll(page, 'failure');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
