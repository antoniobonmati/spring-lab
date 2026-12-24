import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { DataForOneTestOnly } from './data-for-one-test-only';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(DataForOneTestOnly);
  fixture.componentRef.setInput('slug', 'data-for-one-test-only');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    settings: () => host.querySelectorAll('app-setting').length,
    tables: () =>
      [...host.querySelectorAll('.after figure')].map((figure) => [
        clean(figure.querySelector('figcaption')),
        ...[...figure.querySelectorAll('tbody td')].map(clean),
      ]),
    results: () => [...host.querySelectorAll('app-test-run li')].map(clean),
    summary: () => clean(host.querySelector('app-test-run output')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () => host.querySelector('app-code-behind pre code')?.textContent,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const right = 'It fails: the book is still there';

describe('Data for one test only', () => {
  afterEach(() => localStorage.clear());

  it('shows the two tests in order before the run, without saying what happens', async () => {
    const lesson = await render();

    expect(lesson.results()).toEqual(['addsABook ?', 'startsEmpty ?']);
    expect(lesson.tables()).toEqual([
      ['after addsABook', '?'],
      ['after startsEmpty', '?'],
    ]);
    expect(lesson.code()).toBe(recording.requestTest);
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays the book that a rollback leaves behind', async () => {
    const lesson = await render();
    await lesson.predict('It passes: the book was rolled back');
    await lesson.run();

    expect(lesson.verdict()).toBe(
      'You said “It passes: the book was rolled back”. It fails: the book is still there.',
    );
    expect(lesson.results()[0]).toBe('addsABook passed');
    expect(lesson.results()[1]).toContain('startsEmpty failed');
    expect(lesson.tables()).toEqual([
      ['after addsABook', 'Emma'],
      ['after startsEmpty', 'Emma'],
    ]);
  });

  it.each([
    { way: 'nothing', first: 'Emma', second: 'Emma', failures: 1, code: recording.nothingTest },
    {
      way: 'rolledBack',
      first: 'no rows',
      second: 'no rows',
      failures: 0,
      code: recording.rolledBackTest,
    },
    { way: 'deleted', first: 'Emma', second: 'no rows', failures: 0, code: recording.deletedTest },
  ])('keeps data apart by: $way', async ({ way, first, second, failures, code }) => {
    const lesson = await render();
    await lesson.predict(right);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right, it fails: the book is still there.');

    await lesson.choose('way', way);

    expect(lesson.tables()).toEqual([
      ['after addsABook', first],
      ['after startsEmpty', second],
    ]);
    expect(lesson.summary()).toBe(`Tests run: 2, Failures: ${failures}`);
    expect(lesson.code()).toBe(code);
  });

  it('passes in the other order, although nothing was cleaned', async () => {
    const lesson = await render();
    await lesson.predict(right);
    await lesson.run();
    await lesson.choose('way', 'nothing');

    await lesson.choose('order', 'countingFirst');

    expect(lesson.results()).toEqual(['startsEmpty passed', 'addsABook passed']);
    expect(lesson.tables()).toEqual([
      ['after startsEmpty', 'no rows'],
      ['after addsABook', 'Emma'],
    ]);
  });

  it('ends with a solution made of the recorded test', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([recording.solutionTest]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(right);
    expect(TestBed.inject(Progress).isDone('data-for-one-test-only')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('data-for-one-test-only')).toBe(true);
  });

  it('gives the answer that the recorded run bears out', () => {
    const { result, rows } = recording.runs.request.countingSecond;
    expect(result.failure).not.toBe('');
    expect(rows).toEqual(['Emma']);
  });
});
