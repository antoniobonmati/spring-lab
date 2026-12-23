import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/first-beans/let-spring-create-it';

test('the second Greeter appears on the run, by keyboard', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const spring = page.getByRole('region', { name: 'Spring keeps' }).getByRole('listitem');
  const printed = page.getByRole('region', { name: 'The application printed' });
  await expect(printed.getByRole('listitem')).toHaveCount(1);
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: '1', exact: true }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');

  await expect(page.locator('.why h2')).toHaveText('Not quite: it makes 2, both while it starts.');
  await expect(spring.first()).toContainText('Greeter');
  await expect(printed.getByRole('listitem')).toHaveCount(2);
  await expectNoSidewaysScroll(page, 'after the run');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
