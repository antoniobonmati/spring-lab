import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/status-codes/created-not-just-ok';

test('a POST is 200 until you say it created something, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response.locator('output')).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '201' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it is 200.');
  await expect(response.locator('output')).toHaveText('200 OK');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: 'Returns a ResponseEntity' }).press('Space');
  await expect(response.locator('output')).toHaveText('201 Created');
  await expect(page.getByRole('region', { name: 'Following the address' })).toContainText('Emma');
  await expectNoSidewaysScroll(page, 'following the address');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
