import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { TestWhoMayEnter } from './test-who-may-enter';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(TestWhoMayEnter);
  fixture.componentRef.setInput('slug', 'test-who-may-enter');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (rules: string) => click(`input[name="rules"][value="${rules}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    settings: () => host.querySelectorAll('app-setting').length,
    gates: () =>
      [...host.querySelectorAll('.gates tbody tr')].map((row) =>
        [...row.querySelectorAll('th, td')].map(clean),
      ),
    results: () => [...host.querySelectorAll('app-test-run li')].map(clean),
    summary: () => clean(host.querySelector('app-test-run output')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () => [...host.querySelectorAll('app-code-behind pre code')].map((c) => c.textContent),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

describe('Test who may enter', () => {
  afterEach(() => localStorage.clear());

  it('shows one test and the gates before the run, without saying what happens', async () => {
    const lesson = await render();

    expect(lesson.gates()).toEqual([
      ['CSRF token sent?', '?'],
      ['Is Ben an admin?', '?'],
      ['Your method', '?'],
    ]);
    expect(lesson.results()).toEqual(['benMayNotDelete ?']);
    expect(lesson.summary()).toBe('?');
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays the test that still passes without the rule', async () => {
    const lesson = await render();
    await lesson.predict('It fails: Ben gets 204');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said “It fails: Ben gets 204”. It still passes.');
    expect(lesson.results()[0]).toBe('benMayNotDelete passed');
    expect(lesson.results()[1]).toContain('benMayNotDeleteWithAToken failed');
    expect(lesson.summary()).toBe('Tests run: 2, Failures: 1');
    expect(lesson.gates()).toEqual([
      ['CSRF token sent?', 'no: 403', 'yes'],
      ['Is Ben an admin?', 'not asked', 'no rule asks'],
      ['Your method', 'not reached', 'runs: 204'],
    ]);
    expect(lesson.code()).toEqual([recording.test, recording.removedRules]);
  });

  it('shows both tests passing while the rule is there', async () => {
    const lesson = await render();
    await lesson.predict('It still passes');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: it still passes.');

    await lesson.choose('kept');

    expect(lesson.summary()).toBe('Tests run: 2, Failures: 0');
    expect(lesson.gates()).toEqual([
      ['CSRF token sent?', 'no: 403', 'yes'],
      ['Is Ben an admin?', 'not asked', 'no: 403'],
      ['Your method', 'not reached', 'not reached'],
    ]);
    expect(lesson.code()).toEqual([recording.test, recording.keptRules]);
  });

  it('ends with a solution made of the recorded test', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([recording.solutionTest]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('It still passes');
    expect(TestBed.inject(Progress).isDone('test-who-may-enter')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('test-who-may-enter')).toBe(true);
  });

  it('gives the answer that the recorded run bears out', () => {
    expect(recording.runs.removed[0].result.failure).toBe('');
  });
});
