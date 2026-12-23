import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('the call that skips the transaction shows the transactions of each call', async ({
  page,
}) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const boxes = page.locator('div.tx');

  await page.goto('/learn/proxies/the-call-that-skips-the-transaction', {
    waitUntil: 'networkidle',
  });
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '0', exact: true }).check();
  await run.click();
  await expect(boxes).toHaveCount(1);
  await expect(page.locator('.audit')).toHaveText('0');
  await expectNoSidewaysScroll(page, 'on this');

  await page.getByRole('radio', { name: 'self.audit(item) on the injected bean' }).check();
  // The new setup clears the last prediction: wait for that before the next one.
  await expect(run).toBeDisabled();
  await page.getByRole('radio', { name: '1', exact: true }).check();
  await run.click();
  await expect(boxes).toHaveCount(2);
  await expect(page.locator('.audit')).toHaveText('1');
  await expectNoSidewaysScroll(page, 'through self');

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
