import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ARealDatabaseInATest } from './a-real-database-in-a-test';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(ARealDatabaseInATest);
  fixture.componentRef.setInput('slug', 'a-real-database-in-a-test');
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
    inserts: () => [...host.querySelectorAll('.inserts li')].map(clean),
    table: () => clean(host.querySelector('.after')),
    summary: () => clean(host.querySelector('app-test-run output')),
    failure: () => clean(host.querySelector('app-test-run li span')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () =>
      [...host.querySelectorAll('app-code-behind pre code')].map((code) => code.textContent),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const right = 'The book after the second Dune is refused';
const all = 'In the table afterwards: Dune, Emma, Ulysses';

describe('A real database in a test', () => {
  afterEach(() => localStorage.clear());

  it('shows the list to import before the run, without saying what happens', async () => {
    const lesson = await render();

    expect(lesson.inserts()).toEqual(['Dune ?', 'Emma ?', 'Dune ?', 'Ulysses ?']);
    expect(lesson.table()).toBe('In the table afterwards: ?');
    expect(lesson.summary()).toBe('?');
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays PostgreSQL refusing the book after the duplicate', async () => {
    const lesson = await render();
    await lesson.predict('It passes too');
    await lesson.run();

    expect(lesson.verdict()).toBe(
      'You said “It passes too”. The book after the second Dune is refused.',
    );
    expect(lesson.inserts()).toEqual([
      'Dune added',
      'Emma added',
      'Dune error: duplicate',
      'Ulysses refused',
    ]);
    expect(lesson.table()).toBe('In the table afterwards: nothing');
    expect(lesson.failure()).toContain('current transaction is aborted');
    expect(lesson.code()).toEqual([recording.catching, recording.postgresTest, recording.table]);
  });

  it.each([
    {
      database: 'h2',
      writing: 'catching',
      inserts: ['Dune added', 'Emma added', 'Dune error: duplicate', 'Ulysses added'],
      table: all,
      failures: 0,
    },
    {
      database: 'postgres',
      writing: 'onConflict',
      inserts: ['Dune added', 'Emma added', 'Dune skipped', 'Ulysses added'],
      table: all,
      failures: 0,
    },
    {
      database: 'h2',
      writing: 'onConflict',
      inserts: ['Dune cannot be read', 'Emma not sent', 'Dune not sent', 'Ulysses not sent'],
      table: 'In the table afterwards: nothing',
      failures: 1,
    },
  ])('replays $writing on $database', async ({ database, writing, inserts, table, failures }) => {
    const lesson = await render();
    await lesson.predict(right);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: the book after the second Dune is refused.');

    await lesson.choose('database', database);
    await lesson.choose('writing', writing);

    expect(lesson.inserts()).toEqual(inserts);
    expect(lesson.table()).toBe(table);
    expect(lesson.summary()).toBe(`Tests run: 1, Failures: ${failures}`);
  });

  it('ends with a solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([
      recording.solutionEntity,
      recording.solutionRepository,
      recording.solutionTest,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(right);
    expect(TestBed.inject(Progress).isDone('a-real-database-in-a-test')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('a-real-database-in-a-test')).toBe(true);
  });

  it('gives the answer that the recorded run bears out', () => {
    const { answers, result } = recording.runs.catchingPostgres;
    expect(answers[2]).toBe('duplicate');
    expect(answers[3]).toBe('refused');
    expect(result.failure).toContain('current transaction is aborted');
  });
});
