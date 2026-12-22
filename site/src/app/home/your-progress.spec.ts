import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LEVELS } from '../curriculum';
import { YourProgress } from './your-progress';

// Expectations come from the registry, so that writing lessons never changes this test.
const lessons = LEVELS.flatMap((level) => level.groups)
  .flatMap((group) => group.topics)
  .flatMap((topic) => topic.lessons.map((lesson) => ({ ...lesson, topic: topic.slug })));
const written = lessons.filter((lesson) => lesson.load);

async function render(done: readonly string[]) {
  localStorage.setItem('spring-lab:done', JSON.stringify(done));
  TestBed.configureTestingModule({ providers: [provideRouter([])] });
  const fixture = TestBed.createComponent(YourProgress);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  return {
    region: () => host.querySelector('section'),
    text: () => host.textContent?.replace(/\s+/g, ' ').trim(),
    link: () => host.querySelector('a'),
  };
}

describe('YourProgress', () => {
  afterEach(() => localStorage.clear());

  it.each([
    { visitor: 'a new visitor', done: [] },
    { visitor: 'somebody with only lessons that are gone', done: ['gone'] },
  ])('shows nothing to $visitor', async ({ done }) => {
    const yours = await render(done);

    expect(yours.region()).toBeNull();
    expect(yours.text()).toBe('');
  });

  it('counts the done lessons and links the next written one', async () => {
    // Nothing follows the last lesson, so the next one is the first written one not done.
    const last = lessons[lessons.length - 1];
    const next = written.find((lesson) => lesson.slug !== last.slug)!;
    const yours = await render([last.slug, 'gone']);

    const title = yours.region()?.querySelector('h2');
    expect(title?.textContent).toBe('Your progress');
    expect(yours.region()?.getAttribute('aria-labelledby')).toBe(title?.id);
    expect(yours.text()).toContain(`1 of ${lessons.length} lessons done`);
    expect(yours.link()?.textContent?.trim()).toBe(`Continue: ${next.title}`);
    expect(yours.link()?.getAttribute('href')).toBe(`/learn/${next.topic}/${next.slug}`);
  });

  it('says so, without a link, when every written lesson is done', async () => {
    const yours = await render(written.map((lesson) => lesson.slug));

    expect(yours.text()).toContain(`${written.length} of ${lessons.length} lessons done`);
    expect(yours.text()).toContain('You have done every lesson written so far.');
    expect(yours.link()).toBeNull();
  });
});
