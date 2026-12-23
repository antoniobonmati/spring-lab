import { expect, test } from '@playwright/test';
import { consoleProblems, expectNoSidewaysScroll } from '../lesson-checks';

test('every change and paging can be run, without overflow or console errors', async ({ page }) => {
  const problems = consoleProblems(page);
  await page.goto('/learn/api-design/one-page-at-a-time', { waitUntil: 'networkidle' });
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('One page at a time');

  const what = page.getByRole('region', { name: 'What happened' });
  const answer = page.locator('.why[aria-live="polite"]');
  const run = page.getByRole('button', { name: 'Run it' });
  await expect(run).toBeDisabled();
  await expect(what.locator('li')).toHaveCount(6);
  await expectNoSidewaysScroll(page, 'before the run');

  const published = 'publishes a new post';
  const deleted = 'deletes Post 5, which you saw';
  const number = 'its number: ?page=1';
  const after = 'the last post you got: ?before=4';
  for (const { change, paging, says, posts, sql } of [
    { change: published, paging: number, says: 'You said “Nothing”.', posts: 7, sql: 'offset ?' },
    { change: published, paging: after, says: 'Right: nothing', posts: 7, sql: 'id<?' },
    { change: deleted, paging: number, says: 'A post is skipped.', posts: 6, sql: 'offset ?' },
    { change: deleted, paging: after, says: 'Right: nothing', posts: 6, sql: 'id<?' },
  ]) {
    await page.getByRole('radio', { name: change, exact: true }).check();
    await page.getByRole('radio', { name: paging, exact: true }).check();
    // A new setting clears the last prediction: wait for that before the next one.
    await expect(run).toBeDisabled();
    await page.getByRole('radio', { name: 'Nothing', exact: true }).check();
    await run.click();
    await expect(answer).toContainText(says);
    await expect(what.locator('li')).toHaveCount(posts);
    await expect(what).toContainText(sql);
    await expectNoSidewaysScroll(page, `${change}, ${paging}`);
  }

  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  await expectNoSidewaysScroll(page, 'solution');
  expect(problems).toEqual([]);
});
