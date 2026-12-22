import { expect, Page, test } from '@playwright/test';
import { LEVELS, lessonsOf, topicsOnPage } from './registry';

const bodyBackground = (page: Page) =>
  page.evaluate(() => getComputedStyle(document.body).backgroundColor);

test('home answers the opening question by keyboard', async ({ page }) => {
  await page.goto('/');
  // Skip link, home link, theme button, answer 1, answer 2.
  for (let i = 0; i < 5; i++) await page.keyboard.press('Tab');
  await expect(page.getByRole('button', { name: '2', exact: true })).toBeFocused();
  await page.keyboard.press('Enter');

  await expect(page.locator('.cast b')).toHaveText(['#1', '#2']);
  await expect(page.locator('[aria-live="polite"]')).toContainText('Right, two.');
});

test('home has no horizontal overflow', async ({ page }) => {
  const overflow = () =>
    page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);

  await page.getByRole('button', { name: '1', exact: true }).click();
  await expect(page.locator('[aria-live="polite"]')).toContainText('not one');
  expect(await overflow()).toBeLessThanOrEqual(0);
});

test('each level card holds all its text', async ({ page }) => {
  await page.goto('/');
  const cards = page.getByRole('region', { name: 'Levels' }).getByRole('listitem');
  await expect(cards).toHaveCount(3);
  for (const card of await cards.all()) {
    const box = (await card.boundingBox())!;
    const text = (await card.locator('small').boundingBox())!;
    expect(text.y + text.height).toBeLessThan(box.y + box.height);
  }
});

for (const level of LEVELS) {
  test(`the ${level.slug} page has no horizontal overflow`, async ({ page }) => {
    await page.goto(`/learn/${level.slug}`);
    await expect(page.getByRole('region', { name: 'Topics' })).toBeVisible();
    expect(
      await page.evaluate(
        () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
      ),
    ).toBeLessThanOrEqual(0);
  });
}

test('theme persists after reload with no wrong-theme first paint', async ({ page }) => {
  await page.emulateMedia({ colorScheme: 'light' });
  await page.goto('/');
  const button = page.getByRole('button', { name: 'Dark theme' });
  await expect(button).toHaveAttribute('aria-pressed', 'false');
  const light = await bodyBackground(page);
  await button.click();
  await expect(button).toHaveAttribute('aria-pressed', 'true');
  const dark = await bodyBackground(page);
  expect(dark).not.toBe(light);

  await page.reload();
  await expect(button).toHaveAttribute('aria-pressed', 'true');

  // First paint on its own: no app scripts, and stylesheets that arrive late.
  await page.route('**/*.js', (route) => route.abort());
  await page.route('**/*.css', async (route) => {
    await new Promise((resolve) => setTimeout(resolve, 500));
    await route.continue();
  });
  await page.addInitScript(() => {
    const look = () => {
      if (!document.body) return requestAnimationFrame(look);
      document.documentElement.dataset['firstPaint'] = getComputedStyle(
        document.body,
      ).backgroundColor;
      return 0;
    };
    requestAnimationFrame(look);
  });
  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('data-first-paint', dark);
});

test('an unknown URL inside the app shows the not-found page and focuses its heading', async ({
  page,
}) => {
  await page.goto('/', { waitUntil: 'networkidle' });
  await page.evaluate(() => {
    history.pushState(null, '', '/no-such-page');
    dispatchEvent(new PopStateEvent('popstate'));
  });

  const heading = page.getByRole('heading', { level: 1 });
  await expect(heading).toHaveText('Page not found');
  await expect(heading).toBeFocused();
  await expect(page).toHaveTitle('Page not found · Spring Lab');

  await page.getByRole('link', { name: 'Go to the home page' }).click();
  await expect(heading).toHaveText('One prototype bean, three requests. How many objects?');
  await expect(heading).toBeFocused();
  await expect(page).toHaveTitle('Spring Lab');
});

test.describe('without JavaScript', () => {
  test.use({ javaScriptEnabled: false });

  test('the home page links the three levels, in order', async ({ page }) => {
    await page.goto('/');
    const levels = page.getByRole('region', { name: 'Levels' });

    await expect(levels.getByRole('link')).toHaveText(LEVELS.map((level) => level.title));
    for (const level of LEVELS) {
      const lessons = lessonsOf(level);
      const note = lessons.some((lesson) => lesson.load)
        ? `0 of ${lessons.length} lessons done`
        : `${lessons.length} lessons, coming soon`;
      await expect(levels.getByText(note)).toBeVisible();
    }
    // Progress is read in the browser, so the prerendered page shows none of it.
    await expect(page.getByRole('region', { name: 'Your progress' })).toHaveCount(0);
    await expect(page.getByRole('progressbar')).toHaveCount(0);
  });

  for (const level of LEVELS) {
    const topicsOnThePage = topicsOnPage(level);
    const linked = topicsOnThePage
      .filter((topic) => topic.lessons.some((lesson) => lesson.load))
      .map((topic) => topic.title);

    test(`${level.title} has its own readable topic list`, async ({ page }) => {
      await page.goto('/');
      await page.getByRole('link', { name: level.title }).click();

      await expect(page.getByRole('heading', { level: 1 })).toHaveText(level.title);
      await expect(page).toHaveTitle(`${level.title} · Spring Lab`);
      const topics = page.getByRole('region', { name: 'Topics' });
      await expect(topics.locator('strong')).toHaveCount(topicsOnThePage.length);
      await expect(topics.locator('strong').first()).toHaveText(topicsOnThePage[0].title);
      await expect(topics.locator('strong').last()).toHaveText(level.finalProject.title);
      await expect(topics.getByText('Coming soon')).toHaveCount(
        topicsOnThePage.length - linked.length,
      );
      await expect(topics.getByRole('link')).toHaveText(linked);
      await expect(topics.locator('a, button, [tabindex]')).toHaveCount(linked.length);
    });
  }
});
