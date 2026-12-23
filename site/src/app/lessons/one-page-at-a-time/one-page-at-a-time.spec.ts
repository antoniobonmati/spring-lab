import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OnePageAtATime } from './one-page-at-a-time';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(OnePageAtATime);
  fixture.componentRef.setInput('slug', 'one-page-at-a-time');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    meanwhile: (change: string) => click(`input[name="change"][value="${change}"]`),
    askBy: (paging: string) => click(`input[name="variant"][value="${paging}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () => host.querySelector('[setup] code')?.textContent,
    posts: () => [...host.querySelectorAll('.posts li')].map(clean),
    request: () => clean(host.querySelector('.request')),
    sql: () => clean(host.querySelector('.sql')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const again = 'A post comes again';
const skipped = 'A post is skipped';
const nothing = 'Nothing';
const facts = {
  [again]: 'a post comes again',
  [skipped]: 'a post is skipped',
  [nothing]: 'nothing goes wrong',
};

const runs = [
  {
    change: 'published',
    paging: 'number',
    posts: [
      'Post 7 new',
      'Post 6 page 1',
      'Post 5 page 1',
      'Post 4 page 1 and page 2',
      'Post 3 page 2',
      'Post 2 page 2',
      'Post 1',
    ],
    outcome: again,
    says: 'moved one place down',
  },
  {
    change: 'published',
    paging: 'after',
    posts: [
      'Post 7 new',
      'Post 6 page 1',
      'Post 5 page 1',
      'Post 4 page 1',
      'Post 3 page 2',
      'Post 2 page 2',
      'Post 1 page 2',
    ],
    outcome: nothing,
    says: 'older than',
  },
  {
    change: 'deleted',
    paging: 'number',
    posts: [
      'Post 6 page 1',
      'Post 5 page 1, then deleted',
      'Post 4 page 1',
      'Post 3 skipped',
      'Post 2 page 2',
      'Post 1 page 2',
    ],
    outcome: skipped,
    says: 'moved one place up',
  },
  {
    change: 'deleted',
    paging: 'after',
    posts: [
      'Post 6 page 1',
      'Post 5 page 1, then deleted',
      'Post 4 page 1',
      'Post 3 page 2',
      'Post 2 page 2',
      'Post 1 page 2',
    ],
    outcome: nothing,
    says: 'older than',
  },
] as const;

describe('One page at a time', () => {
  afterEach(() => localStorage.clear());

  it('shows the first page, and asks what goes wrong on the second', async () => {
    const lesson = await render();

    expect(lesson.posts()).toEqual([
      'Post 6 page 1',
      'Post 5 page 1',
      'Post 4 page 1',
      'Post 3',
      'Post 2',
      'Post 1',
    ]);
    expect(lesson.request()).toBe('Page 2: GET /posts?page=1');
    expect(lesson.sql()).toBe('');
    expect(lesson.code()).toBe(recording.byNumber);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(runs)('replays page 2: $change, asked by $paging', async (recorded) => {
    const lesson = await render();
    await lesson.meanwhile(recorded.change);
    await lesson.askBy(recorded.paging);
    expect(lesson.code()).toBe(recorded.paging === 'number' ? recording.byNumber : recording.after);

    await lesson.predict(recorded.outcome);
    await lesson.run();

    expect(lesson.posts()).toEqual(recorded.posts);
    expect(lesson.sql()).toBe(recording.runs[recorded.change][recorded.paging].sql);
    expect(lesson.verdict()).toBe(`Right: ${facts[recorded.outcome]}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again after a change', async () => {
    const lesson = await render();
    await lesson.predict(nothing);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “Nothing”. A post comes again.');

    await lesson.meanwhile('deleted');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
    expect(lesson.sql()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.migration,
      recording.book,
      recording.bookRepository,
      recording.bookController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(skipped);
    expect(TestBed.inject(Progress).isDone('one-page-at-a-time')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('one-page-at-a-time')).toBe(true);
  });
});
