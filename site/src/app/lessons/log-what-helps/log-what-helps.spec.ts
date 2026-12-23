import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { LogWhatHelps } from './log-what-helps';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(LogWhatHelps);
  fixture.componentRef.setInput('slug', 'log-what-helps');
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
    code: () =>
      [...host.querySelectorAll('[setup] app-code-sample code')].map((code) => code.textContent),
    log: () => [...host.querySelectorAll('.log li')].map((line) => line.textContent),
    facts: () => [...host.querySelectorAll('.facts li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const facts = (order: string, reason: string, place: string) => [
  `Which order: ${order}`,
  `Why: ${reason}`,
  `The line that failed: ${place}`,
];

const variants = [
  {
    variant: 'messageOnly',
    found: 0,
    facts: facts('not there', 'not there', 'not there'),
    says: 'worse than doing nothing',
  },
  {
    variant: 'orderAndException',
    found: 3,
    facts: facts('found', 'found', 'found'),
    says: 'the last argument',
  },
  {
    variant: 'catchesNothing',
    found: 2,
    facts: facts('not there', 'found', 'found'),
    says: 'does not know which order',
  },
] as const;

describe('Log what helps', () => {
  afterEach(() => localStorage.clear());

  it('shows an empty log and asks how much can be found', async () => {
    const lesson = await render();

    expect(lesson.log()).toEqual([]);
    expect(lesson.facts()).toEqual(facts('?', '?', '?'));
    expect(lesson.code()).toEqual([recording.messageOnly]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the log: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual([recording[recorded.variant]]);

    await lesson.predict(recorded.found);
    await lesson.run();

    expect(lesson.log()).toEqual(recording.runs[recorded.variant].log);
    expect(lesson.facts()).toEqual(recorded.facts);
    expect(lesson.verdict()).toBe(`Right: ${recorded.found} of the 3.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another controller', async () => {
    const lesson = await render();
    await lesson.predict(2);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 2. You can find 0 of the 3.');

    await lesson.choose('catchesNothing');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded file', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.bookController]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(0);
    expect(TestBed.inject(Progress).isDone('log-what-helps')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('log-what-helps')).toBe(true);
  });
});
