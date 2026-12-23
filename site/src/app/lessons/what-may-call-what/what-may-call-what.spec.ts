import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { WhatMayCallWhat } from './what-may-call-what';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(WhatMayCallWhat);
  fixture.componentRef.setInput('slug', 'what-may-call-what');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    search: (variant: string) => click(`input[name="variant"][value="${variant}"]`),
    rule: (rule: string) => click(`input[name="rule"][value="${rule}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () =>
      [...host.querySelectorAll('[setup] app-code-sample code')].map((code) => code.textContent),
    chain: () => [...host.querySelectorAll('.chain li')].map(clean),
    reports: () => [...host.querySelectorAll('.report h3')].map(clean),
    violations: () => [...host.querySelectorAll('.violations li')].map((line) => line.textContent),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const direct = ['BookController', 'BookRepository'];
const helper = ['BookController', 'BookFinder', 'BookRepository'];

const variants = [
  {
    search: 'direct',
    rule: 'notFromTheWeb',
    guess: 'It fails',
    chain: direct,
    code: [recording.directController, recording.notFromTheWeb],
    says: 'exactly what the rule forbids',
  },
  {
    search: 'direct',
    rule: 'onlyFromServices',
    guess: 'It fails',
    chain: direct,
    code: [recording.directController, recording.onlyFromServices],
    says: 'not one of the classes allowed',
  },
  {
    search: 'helper',
    rule: 'notFromTheWeb',
    guess: 'It passes',
    chain: helper,
    code: [recording.helperController, recording.finder, recording.notFromTheWeb],
    says: 'another road',
  },
  {
    search: 'helper',
    rule: 'onlyFromServices',
    guess: 'It fails',
    chain: helper,
    code: [recording.helperController, recording.finder, recording.onlyFromServices],
    says: 'not a service',
  },
] as const;

describe('What may call what?', () => {
  afterEach(() => localStorage.clear());

  it('shows a passing endpoint test and asks about the other one', async () => {
    const lesson = await render();

    expect(lesson.chain()).toEqual(direct);
    expect(lesson.reports()).toEqual(['Test of the endpoint: passes', 'Architecture test: ?']);
    expect(lesson.violations()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the rule: $search, $rule', async (recorded) => {
    const lesson = await render();
    await lesson.search(recorded.search);
    await lesson.rule(recorded.rule);
    expect(lesson.chain()).toEqual(recorded.chain);
    expect(lesson.code()).toEqual(recorded.code);

    await lesson.predict(recorded.guess);
    await lesson.run();

    const fails = recorded.guess === 'It fails';
    expect(lesson.reports()).toEqual([
      'Test of the endpoint: passes',
      `Architecture test: ${fails ? 'fails' : 'passes'}`,
    ]);
    expect(lesson.violations()).toEqual(recording.runs[recorded.search][recorded.rule]);
    expect(lesson.verdict()).toBe(`Right: ${recorded.guess.toLowerCase()}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another rule', async () => {
    const lesson = await render();
    await lesson.predict('It passes');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “It passes”. It fails.');

    await lesson.rule('onlyFromServices');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded test', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.architectureTest]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('It fails');
    expect(TestBed.inject(Progress).isDone('what-may-call-what')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('what-may-call-what')).toBe(true);
  });
});
