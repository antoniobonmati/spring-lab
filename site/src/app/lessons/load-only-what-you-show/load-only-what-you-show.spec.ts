import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { LoadOnlyWhatYouShow } from './load-only-what-you-show';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(LoadOnlyWhatYouShow);
  fixture.componentRef.setInput('slug', 'load-only-what-you-show');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (variant: string) => click(`input[name="variant"][value="${variant}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () => host.querySelector('[setup] code')?.textContent,
    screen: () => [...host.querySelectorAll('.screen li')].map(clean),
    columns: () =>
      [...host.querySelectorAll('.columns > div')].map((column) =>
        [clean(column.querySelector('dt')), clean(column.querySelector('dd'))].join(': '),
      ),
    sql: () => clean(host.querySelector('.replay .sql')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const everything = ['id: 3 characters', 'title: 43 characters', 'body: 30,000 characters'];
const titlesOnly = ['id: 3 characters', 'title: 43 characters', 'body: not read'];

const variants = [
  { variant: 'entities', code: recording.fromEntities, columns: everything, says: 'a whole row' },
  { variant: 'lazyBody', code: recording.lazyArticle, columns: everything, says: 'a hint' },
  { variant: 'records', code: recording.repository, columns: titlesOnly, says: 'its components' },
] as const;

describe('Load only what you show', () => {
  afterEach(() => localStorage.clear());

  it('shows the screen, and asks for a prediction before the database answers', async () => {
    const lesson = await render();

    expect(lesson.screen()).toEqual(recording.runs.entities.titles);
    expect(lesson.columns()).toEqual(['id: ?', 'title: ?', 'body: ?']);
    expect(lesson.sql()).toBe('');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays what the database sent: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict('Only the titles');
    await lesson.run();

    expect(lesson.columns()).toEqual(recorded.columns);
    expect(lesson.sql()).toBe(recording.runs[recorded.variant].sql);
    expect(lesson.screen()).toEqual(recording.runs[recorded.variant].titles);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('says whether the prediction was right, and asks again for another list', async () => {
    const lesson = await render();

    await lesson.predict('Only the titles');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “Only the titles”. The database sent every body too.');

    await lesson.choose('records');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.sql()).toBe('');
    await lesson.predict('Only the titles');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: the database sent no body.');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.migration,
      recording.book,
      recording.bookTitle,
      recording.bookRepository,
      recording.bookController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('Every body too');
    expect(TestBed.inject(Progress).isDone('load-only-what-you-show')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('load-only-what-you-show')).toBe(true);
  });
});
