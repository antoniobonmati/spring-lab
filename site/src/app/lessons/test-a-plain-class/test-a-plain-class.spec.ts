import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { TestAPlainClass } from './test-a-plain-class';
import recording from './recording.json';

const slug = 'test-a-plain-class';

async function render() {
  const fixture = TestBed.createComponent(TestAPlainClass);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const codes = (selector: string) =>
    [...host.querySelectorAll(selector)].map((code) => code.textContent);
  return {
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    all,
    text: (selector: string) => clean(host.querySelector(selector)),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    code: () => codes('[aria-labelledby="code-title"] app-code-sample code'),
    solutionCode: () => codes('app-build-it details app-code-sample code'),
  };
}

const RIGHT = 'Both pass';

describe('Test a plain class', () => {
  afterEach(() => localStorage.clear());

  it('shows which days the code calls late, and not yet what the tests say', async () => {
    const lesson = await render();

    expect(lesson.all('.days li')).toHaveLength(20);
    expect(lesson.all('.days li.late')[0]).toBe('14 late not asked');
    expect(lesson.all('.days li.asked')).toEqual(['3 in time asked', '20 late asked']);
    expect(lesson.all('app-test-run li')).toEqual(['aFewDaysIsNotLate ?', 'manyDaysIsLate ?']);
    expect(lesson.verdict()).toBe('');
  });

  it('passes both tests on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: both pass.');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 2, Failures: 0');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['One fails', 'Both fail'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: both pass.');
  });

  it('then fails on day 14 with a third test, until the code is right', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    await lesson.run();

    await lesson.choose('tests', 'three');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 3, Failures: 1');
    expect(lesson.all('app-test-run li')[1]).toBe(
      `theFourteenthDayIsNotLate failed ${recording.runs[1].results[1].failure}`,
    );
    expect(lesson.all('.days li.asked')[1]).toBe('14 late asked');

    await lesson.choose('code', '>');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 3, Failures: 0');
    expect(lesson.all('.days li.late')[0]).toBe('15 late not asked');
    expect(lesson.code()).toEqual([recording.exclusive, recording.three]);
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.inclusive, recording.two]);
    expect(lesson.solutionCode()).toEqual([recording.solution, recording.solutionTest]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const asked = recording.runs.find(({ code, tests }) => code === '>=' && tests === 2)!;
    expect(asked.results.map(({ failure }) => failure)).toEqual(['', '']);
  });
});
