import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { EveryRequestPassesAFilter } from './every-request-passes-a-filter';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(EveryRequestPassesAFilter);
  fixture.componentRef.setInput('slug', 'every-request-passes-a-filter');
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
    requests: () =>
      [...host.querySelectorAll('.requests > li')].map((request) =>
        [...request.querySelectorAll('h3, .path li, .result')].map(clean),
      ),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const all = 'GET /products';
const missing = 'GET /products/99';
const nowhere = 'GET /nowhere';
const stopped = ['Filters: stopped', 'Your method: not called'];
const ran = ['Filters: passed', 'Your method: ran'];
const threw = ['Filters: passed', 'Your method: ran, and threw 404'];

const variants = [
  {
    variant: 'starter',
    code: recording.dependency,
    status: 401,
    requests: [
      [all, ...stopped, 'Answer: 401'],
      [missing, ...stopped, 'Answer: 401'],
      [nowhere, ...stopped, 'Answer: 401'],
    ],
    says: 'before any method is looked for',
  },
  {
    variant: 'open',
    code: recording.open,
    status: 401,
    requests: [
      [all, ...ran, 'Answer: 200'],
      [missing, ...threw, 'Error page /error: stopped by the filters', 'Answer: 401'],
      [nowhere, ...stopped, 'Answer: 401'],
    ],
    says: 'second time',
  },
  {
    variant: 'errors',
    code: recording.errors,
    status: 404,
    requests: [
      [all, ...ran, 'Answer: 200'],
      [missing, ...threw, 'Error page /error: let through', 'Answer: 404'],
      [nowhere, ...stopped, 'Answer: 401'],
    ],
    says: 'gets out',
  },
] as const;

describe('Every request passes a filter', () => {
  afterEach(() => localStorage.clear());

  it('shows the three requests before anything is sent', async () => {
    const lesson = await render();

    expect(lesson.requests()).toEqual([all, missing, nowhere].map((path) => [path, 'Answer: ?']));
    expect(lesson.code()).toBe(recording.dependency);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays how far each request gets: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict(recorded.status);
    await lesson.run();

    expect(lesson.requests()).toEqual(recorded.requests);
    expect(lesson.verdict()).toBe(`Right: it answers ${recorded.status}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for other rules', async () => {
    const lesson = await render();
    await lesson.choose('open');
    await lesson.predict(404);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 404. It answers 401.');

    await lesson.choose('errors');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.dependency,
      recording.bookRules,
      recording.bookController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(404);
    expect(TestBed.inject(Progress).isDone('every-request-passes-a-filter')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('every-request-passes-a-filter')).toBe(true);
  });
});
