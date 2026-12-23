import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

const lesson = '/learn/layers/controller-service-repository';

test('@Component serves as well as @Service, and nothing at all does not', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto(lesson, { waitUntil: 'networkidle' });
  const response = page.getByRole('region', { name: 'The response' });
  await expect(response).toHaveText('?');
  await expectNoSidewaysScroll(page, 'before the run');

  await page.getByRole('radio', { name: 'It saves what its methods change' }).press('Space');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeEnabled();
  await run.press('Enter');
  await expect(page.locator('.why h2')).toHaveText('Not quite: it does nothing more.');
  await expect(response).toContainText('200');
  await expectNoSidewaysScroll(page, 'after the run');

  await page.getByRole('radio', { name: '@Component', exact: true }).press('Space');
  await expect(response).toContainText('"title":"Dune"');
  await page.getByRole('radio', { name: 'Nothing', exact: true }).press('Space');
  await expect(response).toContainText('Did not start');
  await expectNoSidewaysScroll(page, 'without an annotation');

  await page.locator('app-build-it summary').press('Enter');
  await expect(page.locator('app-build-it code').last()).toBeVisible();
  await expectNoSidewaysScroll(page, 'with the solution');
  expect(problems).toEqual([]);
});
