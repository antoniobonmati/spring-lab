import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-application/what-did-the-starter-bring';

test('the one dependency unpacks into its libraries, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const parcel = page.getByRole('region', { name: 'In your program' });
  await expect(parcel.locator('li')).toHaveCount(0);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'Just 1' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');

  await expect(page.locator('.why h2')).toContainText('You said “Just 1”. It is ');
  const total = Number(await parcel.locator('output').textContent());
  await expect(parcel.locator('li')).toHaveCount(total);
  await expect(parcel).toContainText('tomcat-embed-core');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
