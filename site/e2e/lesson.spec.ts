import { expect, Page, test } from '@playwright/test';
import { LEVELS, lessonsOf, topicsOf } from './registry';

const lesson = '/learn/beans/how-many-objects';

// The numbers the lesson page shows come from the registry, not from this file.
const deepKnowledge = LEVELS.find((level) => level.slug === 'deep-knowledge')!;
const beans = topicsOf(deepKnowledge).find((topic) => topic.slug === 'beans')!;
const written = beans.lessons.filter((lesson) => lesson.load).length;
const comingSoon = beans.lessons.length - written;

const replay = (page: Page) => page.getByRole('region', { name: 'What happened' });
const shown = (page: Page) => replay(page).locator('output');
const verdict = (page: Page) => page.locator('.why[aria-live="polite"]');
const run = (page: Page) => page.getByRole('button', { name: 'Run it' });
const scope = (page: Page, name: string) => page.getByRole('radio', { name });
const prediction = (page: Page, count: number) =>
  page.getByRole('radio', { name: String(count), exact: true });

test('the whole lesson works by keyboard', async ({ page }) => {
  await page.goto('/', { waitUntil: 'networkidle' });
  await page.getByRole('button', { name: '2', exact: true }).press('Enter');
  await page.getByRole('link', { name: 'See it run' }).press('Enter');

  const heading = page.getByRole('heading', { level: 1 });
  await expect(heading).toHaveText('One bean, how many objects?');
  await expect(heading).toBeFocused();
  await expect(page).toHaveTitle('One bean, how many objects? · Spring Lab');
  await expect(run(page)).toBeDisabled();
  await expect(page.getByText('Pick an answer first.')).toBeVisible();

  // The scope, then the prediction.
  await page.keyboard.press('Tab');
  await expect(scope(page, 'singleton')).toBeFocused();
  await expect(scope(page, 'singleton')).toBeChecked();
  await page.keyboard.press('Tab');
  await page.keyboard.press('ArrowRight');
  await expect(prediction(page, 2)).toBeChecked();
  await expect(run(page)).toBeEnabled();
  await page.keyboard.press('Tab');
  await expect(run(page)).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(verdict(page)).toContainText('You said 2. Spring made 1.');
  await expect(shown(page)).toHaveText(['1', '2', '3']);

  // Back to the scope: a change asks for a new prediction.
  await page.keyboard.press('Shift+Tab');
  await page.keyboard.press('Shift+Tab');
  await expect(scope(page, 'singleton')).toBeFocused();
  await page.keyboard.press('ArrowDown');
  await expect(scope(page, 'prototype')).toBeChecked();
  await expect(verdict(page)).toBeEmpty();
  await expect(shown(page)).toHaveText(['?', '?', '?']);
  await expect(run(page)).toBeDisabled();

  await page.keyboard.press('Tab');
  await page.keyboard.press('ArrowRight');
  await expect(run(page)).toBeEnabled();
  await page.keyboard.press('Tab');
  await page.keyboard.press('Enter');
  await expect(verdict(page)).toContainText('Right: 2.');
  await expect(shown(page)).toHaveText(['0', '0', '0']);

  await page.keyboard.press('Shift+Tab');
  await page.keyboard.press('Shift+Tab');
  await page.keyboard.press('ArrowDown');
  await expect(scope(page, 'request')).toBeChecked();
  await expect(run(page)).toBeDisabled();
  await page.keyboard.press('Tab');
  await page.keyboard.press('ArrowLeft');
  await expect(prediction(page, 3)).toBeChecked();
  await expect(run(page)).toBeEnabled();
  await page.keyboard.press('Tab');
  await page.keyboard.press('Enter');
  await expect(verdict(page)).toContainText('Right: 3.');
  await expect(shown(page)).toHaveText(['1', '1', '1']);
});

test('the lesson has no horizontal overflow and no console errors', async ({ page }) => {
  const errors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error' || message.type() === 'warning') errors.push(message.text());
  });
  page.on('pageerror', (error) => errors.push(error.message));
  const overflow = () =>
    page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );

  await page.goto(lesson, { waitUntil: 'networkidle' });
  expect(await overflow()).toBeLessThanOrEqual(0);

  for (const { name, shows } of [
    { name: 'singleton', shows: ['1', '2', '3'] },
    { name: 'prototype', shows: ['0', '0', '0'] },
    { name: 'request', shows: ['1', '1', '1'] },
  ]) {
    await scope(page, name).check();
    // The new scope clears the last prediction: wait for that before making the next one.
    if (name !== 'singleton') await expect(run(page)).toBeDisabled();
    await prediction(page, 3).check();
    await run(page).click();
    await expect(shown(page)).toHaveText(shows);
    expect(await overflow(), name).toBeLessThanOrEqual(0);
  }
  await page.locator('app-build-it summary').click();
  await expect(page.locator('app-build-it code').first()).toBeVisible();
  expect(await overflow(), 'solution').toBeLessThanOrEqual(0);
  expect(errors).toEqual([]);
});

test('the diagram stops before the code and the text below it', async ({ page }) => {
  await page.goto(lesson, { waitUntil: 'networkidle' });
  await prediction(page, 2).check();
  await run(page).click();
  const code = page.getByRole('region', { name: 'The code behind it' });

  for (const title of ['The code behind it', 'In depth', 'When one object is a bug']) {
    await page
      .getByRole('heading', { name: title })
      .evaluate((heading) => heading.scrollIntoView({ block: 'center' }));
    const box = (await replay(page).boundingBox())!;
    expect(box.y + box.height, title).toBeLessThanOrEqual((await code.boundingBox())!.y);
  }
});

test('the text after the experiment uses the desktop width in readable lines', async ({ page }) => {
  await page.goto(lesson);
  const code = (await page.getByRole('region', { name: 'The code behind it' }).boundingBox())!;
  const topics = page.locator('app-in-depth section');
  await expect(topics).toHaveCount(7);
  const boxes = await topics.evaluateAll((all) =>
    all.map((topic) => {
      const { x, right } = topic.getBoundingClientRect();
      const text = topic.querySelector('p, li')!.getBoundingClientRect();
      return { x, right, text: text.width };
    }),
  );

  // Two columns on desktop, one on phones; both reach the edges of the code above.
  const desktop = page.viewportSize()!.width > 860;
  expect(new Set(boxes.map((box) => Math.round(box.x))).size).toBe(desktop ? 2 : 1);
  expect(Math.max(...boxes.map((box) => box.right))).toBeCloseTo(code.x + code.width, 0);
  for (const box of boxes) expect(box.text).toBeLessThanOrEqual(720);
});

test('the replay appears at once with reduced motion', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto(lesson, { waitUntil: 'networkidle' });
  await prediction(page, 1).check();
  await run(page).click();

  // Two stores and one header count in each of the three requests.
  const moving = replay(page).locator('.user[data-instance], output');
  await expect(moving).toHaveCount(9);
  for (const part of await moving.all()) {
    await expect(part).toHaveCSS('animation-name', 'none');
    await expect(part).toHaveCSS('opacity', '1');
  }
});

test('progress shows on the home page and the lesson after a reload', async ({ page }) => {
  await page.goto('/');
  const levels = page.getByRole('region', { name: 'Levels' });
  const topics = page.getByRole('region', { name: 'Topics' });
  await expect(
    levels.getByText(`0 of ${lessonsOf(deepKnowledge).length} lessons done`),
  ).toBeVisible();
  await levels.getByRole('link', { name: 'Deep knowledge' }).click();
  await expect(topics.getByText(`0 of ${beans.lessons.length} lessons done`)).toBeVisible();
  await topics.getByRole('link', { name: 'Beans and scopes' }).click();

  await prediction(page, 1).check();
  await run(page).click();
  const lessons = page.getByRole('navigation', { name: 'Lessons in Beans and scopes' });
  await expect(lessons.getByText('Done', { exact: true })).toBeVisible();

  await page.reload();
  await expect(lessons.getByText('Done', { exact: true })).toBeVisible();
  await page.getByRole('main').getByRole('link', { name: 'Deep knowledge' }).click();
  await expect(topics.getByText(`1 of ${beans.lessons.length} lessons done`)).toBeVisible();
  await page.goto('/');
  await expect(
    levels.getByText(`1 of ${lessonsOf(deepKnowledge).length} lessons done`),
  ).toBeVisible();
});

test('a first done lesson brings up progress on the home page', async ({ page }) => {
  const total = LEVELS.flatMap(lessonsOf).length;
  // The next written lesson after the guide one, or else the first other one.
  const all = LEVELS.flatMap(lessonsOf).filter((item) => item.load);
  const guide = all.findIndex((item) => item.slug === 'how-many-objects');
  const next = all[guide + 1] ?? all.find((item) => item.slug !== 'how-many-objects');
  const yours = page.getByRole('region', { name: 'Your progress' });
  const home = async () => {
    await expect(yours.getByText(`1 of ${total} lessons done`)).toBeVisible();
    const bar = page.getByRole('progressbar', { name: 'Deep knowledge progress' });
    await expect(bar).toHaveAttribute('value', '1');
    await expect(bar).toHaveAttribute('max', String(lessonsOf(deepKnowledge).length));
    await expect(page.getByRole('progressbar')).toHaveCount(1);
    if (next) {
      await expect(yours.getByRole('link', { name: `Continue: ${next.title}` })).toBeVisible();
    } else {
      await expect(yours.getByText('You have done every lesson written so far.')).toBeVisible();
      await expect(yours.getByRole('link')).toHaveCount(0);
    }
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      ),
    ).toBeLessThanOrEqual(0);
  };

  await page.goto('/', { waitUntil: 'networkidle' });
  await expect(page.getByRole('region', { name: 'Levels' })).toBeVisible();
  await expect(yours).toHaveCount(0);
  await expect(page.getByRole('progressbar')).toHaveCount(0);

  await page.goto(lesson, { waitUntil: 'networkidle' });
  await prediction(page, 1).check();
  await run(page).click();
  await page.getByRole('link', { name: 'Spring Lab' }).click();
  await home();

  await page.reload();
  await home();

  if (next) {
    await yours.getByRole('link').press('Enter');
    await expect(page.getByRole('heading', { level: 1 })).toHaveText(next.title);
  }
});

test('the lesson list links only the written lessons', async ({ page }) => {
  await page.goto(lesson);
  const lessons = page.getByRole('navigation', { name: 'Lessons in Beans and scopes' });

  await expect(lessons.getByRole('link')).toHaveCount(written);
  await expect(lessons.locator('[aria-current="page"]')).toHaveText('One bean, how many objects?');
  await expect(lessons.getByText('Coming soon')).toHaveCount(comingSoon);
  await expect(lessons.locator('button, [tabindex]')).toHaveCount(0);
});

// A lesson that is not written yet, for as long as there is one.
const unwritten = LEVELS.flatMap(topicsOf)
  .flatMap(({ slug, lessons }) =>
    lessons.filter((lesson) => !lesson.load).map((lesson) => `/learn/${slug}/${lesson.slug}`),
  )
  .slice(0, 1);

for (const url of [...unwritten, '/learn/proxies/how-many-objects', '/learn/no-such-level']) {
  test(`${url} shows the not-found page`, async ({ page }) => {
    const response = await page.goto(url, { waitUntil: 'networkidle' });

    expect(response?.status()).toBe(404);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Page not found');
    await expect(page).toHaveTitle('Page not found · Spring Lab');
  });
}

test.describe('without JavaScript', () => {
  test.use({ javaScriptEnabled: false });

  test('the lesson text is readable', async ({ page }) => {
    await page.goto(lesson);

    await expect(page.getByRole('heading', { level: 1 })).toHaveText('One bean, how many objects?');
    await expect(page.getByText('Beans and scopes, lesson 1')).toBeVisible();
    await expect(page.getByText('Then three visitors send one request each')).toBeVisible();
    await expect(page.getByRole('heading', { name: 'In depth' })).toBeVisible();
    await expect(page.getByText('A bean definition is a recipe')).toBeVisible();
    await expect(page.getByText('public class CartStore').first()).toBeVisible();
  });

  test('the solution opens and closes without JavaScript', async ({ page }) => {
    await page.goto(lesson);
    const solution = page.locator('app-build-it details');

    await expect(solution).not.toHaveAttribute('open');
    await page.locator('app-build-it summary').click();
    await expect(solution).toHaveAttribute('open');
    await expect(solution.getByText('public class VisitCounter')).toBeVisible();
    await page.locator('app-build-it summary').click();
    await expect(solution).not.toHaveAttribute('open');
  });
});
