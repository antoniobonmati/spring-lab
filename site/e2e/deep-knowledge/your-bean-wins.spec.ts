import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('your bean wins shows which mapper answers for each way', async ({ page }) => {
  const problems = consoleProblems(page);
  const run = page.getByRole('button', { name: 'Run it' });
  const response = page.locator('.response output');

  await page.goto('/learn/auto-configuration/your-bean-wins', { waitUntil: 'networkidle' });
  await expectNoSidewaysScroll(page, 'before the run');

  for (const { way, answer, body, mappers } of [
    {
      way: '@Bean JsonMapper',
      answer: 'camelCase, null left out',
      body: '{"firstName":"Ana"}',
      mappers: 1,
    },
    {
      way: '@Bean ObjectMapper',
      answer: 'snake_case, null kept',
      body: '{"first_name":"Ana","nick_name":null}',
      mappers: 2,
    },
    {
      way: '@Bean JsonMapperBuilderCustomizer',
      answer: 'snake_case, null left out',
      body: '{"first_name":"Ana"}',
      mappers: 1,
    },
    {
      way: 'you do not only the setting',
      answer: 'snake_case, null kept',
      body: '{"first_name":"Ana","nick_name":null}',
      mappers: 1,
    },
  ]) {
    await page.getByRole('radio', { name: way, exact: true }).check();
    // A new way clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: answer, exact: true }).check();
    await run.click();
    await expect(response).toHaveText(body);
    await expect(page.locator('.mapper')).toHaveCount(mappers);
    await expectNoSidewaysScroll(page, way);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
