import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { IsItHealthy } from './is-it-healthy';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(IsItHealthy);
  fixture.componentRef.setInput('slug', 'is-it-healthy');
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
    database: () => clean(host.querySelector('.database')),
    answers: () => [...host.querySelectorAll('.probes li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () => host.querySelector('app-code-behind pre code')?.textContent,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const row = (path: string, answer: string) => `GET /actuator/${path} ${answer}`;

describe('Is it healthy?', () => {
  afterEach(() => localStorage.clear());

  it('shows a stopped database and no answers before the run', async () => {
    const lesson = await render();

    expect(lesson.database()).toBe('PostgreSQL: stopped');
    expect(lesson.answers()).toEqual([
      row('health', '?'),
      row('health/readiness', '?'),
      row('health/liveness', '?'),
    ]);
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays readiness saying UP without a database', async () => {
    const lesson = await render();
    await lesson.predict('503: the database is down');
    await lesson.run();

    expect(lesson.verdict()).toBe(
      'You said “503: the database is down”. By default it answers 200 UP.',
    );
    expect(lesson.answers()).toEqual([
      row('health', '503 DOWN'),
      row('health/readiness', '200 UP'),
      row('health/liveness', '200 UP'),
    ]);
    expect(lesson.code()).toBeUndefined();
  });

  it.each([
    { checks: 'usual', database: 'running', answers: ['200 UP', '200 UP', '200 UP'] },
    { checks: 'withDatabase', database: 'running', answers: ['200 UP', '200 UP', '200 UP'] },
    { checks: 'withDatabase', database: 'stopped', answers: ['503 DOWN', '503 DOWN', '200 UP'] },
  ])('answers with $checks, database $database', async ({ checks, database, answers }) => {
    const lesson = await render();
    await lesson.predict('200 UP');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: 200 UP, by default.');

    await lesson.choose('checks', checks);
    await lesson.choose('database', database);

    expect(lesson.database()).toBe(`PostgreSQL: ${database}`);
    expect(lesson.answers()).toEqual([
      row('health', answers[0]),
      row('health/readiness', answers[1]),
      row('health/liveness', answers[2]),
    ]);
    expect(lesson.code()).toBe(checks === 'usual' ? undefined : recording.properties);
  });

  it('ends with a solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([recording.solution, recording.solutionProperties]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('200 UP');
    expect(TestBed.inject(Progress).isDone('is-it-healthy')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('is-it-healthy')).toBe(true);
  });
});
