import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OneQueryOrAHundred } from './one-query-or-a-hundred';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(OneQueryOrAHundred);
  fixture.componentRef.setInput('slug', 'one-query-or-a-hundred');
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
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () => host.querySelector('[setup] code')?.textContent,
    total: () => clean(host.querySelector('.total')),
    squares: () => host.querySelectorAll('.queries i').length,
    statements: () =>
      [...host.querySelectorAll('.statements li')].map((item) => [
        clean(item.querySelector('b')),
        clean(item.querySelector('code')),
      ]),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const variants = [
  { variant: 'lazy', code: recording.findAll, queries: 101, says: 'one more for every order' },
  { variant: 'eager', code: recording.eagerOrder, queries: 101, says: 'EAGER says when' },
  { variant: 'batch', code: recording.batch, queries: 2, says: 'in one go' },
  { variant: 'join', code: recording.repository, queries: 1, says: 'asks the database to join' },
] as const;

describe('One query, or a hundred?', () => {
  afterEach(() => localStorage.clear());

  it('asks for a prediction before any query is shown', async () => {
    const lesson = await render();

    expect(lesson.total()).toBe('? queries');
    expect(lesson.squares()).toBe(0);
    expect(lesson.statements()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the queries of the list: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict(1);
    await lesson.run();

    expect(lesson.total()).toBe(
      `${recorded.queries} ${recorded.queries === 1 ? 'query' : 'queries'}`,
    );
    expect(lesson.squares()).toBe(recorded.queries);
    expect(lesson.statements()).toEqual(
      recording.runs[recorded.variant].statements.map(({ sql, times }) => [`× ${times}`, sql]),
    );
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('says whether the prediction was right, and asks again for another way', async () => {
    const lesson = await render();

    await lesson.predict(2);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 2. It sent 101 queries.');

    await lesson.choose('join');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.total()).toBe('? queries');
    await lesson.predict(1);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: 1 query.');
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
    await lesson.predict(1);
    expect(TestBed.inject(Progress).isDone('one-query-or-a-hundred')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('one-query-or-a-hundred')).toBe(true);
  });
});
