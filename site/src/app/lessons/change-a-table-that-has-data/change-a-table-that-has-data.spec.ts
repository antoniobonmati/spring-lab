import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ChangeATableThatHasData } from './change-a-table-that-has-data';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(ChangeATableThatHasData);
  fixture.componentRef.setInput('slug', 'change-a-table-that-has-data');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const run = () => host.querySelector<HTMLButtonElement>('.run');
  const rows = (selector: string) =>
    [...host.querySelectorAll<HTMLTableRowElement>(`${selector} tr`)].map((row) =>
      [...row.cells].map(clean).join(' '),
    );
  return {
    choose: (variant: string) => click(`input[name="variant"][value="${variant}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => run()?.disabled,
    sql: () => host.querySelector('[setup] code')?.textContent,
    tests: () => clean(host.querySelector('.tests .status')),
    testRows: () => rows('.tests'),
    production: () => clean(host.querySelector('.production .status')),
    productionRows: () => rows('.production'),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const unchanged = ['name city', 'Ana Madrid', 'Ben Lyon', 'Carla Porto'];

const variants = [
  {
    variant: 'notNull',
    status:
      'The application did not start. ERROR: column "country" of relation "customer" contains null values',
    rows: unchanged,
    answer: 'PostgreSQL has none to give',
  },
  {
    variant: 'withDefault',
    status: 'The application started.',
    rows: ['name city country', 'Ana Madrid unknown', 'Ben Lyon unknown', 'Carla Porto unknown'],
    answer: 'Each old row got the default',
  },
  {
    variant: 'fill',
    status: 'The application started.',
    rows: ['name city country', 'Ana Madrid ES', 'Ben Lyon FR', 'Carla Porto PT'],
    answer: 'A default cannot do that.',
  },
] as const;

describe('Change a table that has data', () => {
  afterEach(() => localStorage.clear());

  it('shows the tests passing and production untouched before the run', async () => {
    const lesson = await render();

    expect(lesson.sql()).toBe(recording.runs.notNull.v2.sql);
    expect(lesson.tests()).toBe('The application started.');
    expect(lesson.testRows()).toEqual(['name city country', 'no rows']);
    expect(lesson.production()).toBe('Not started yet.');
    expect(lesson.productionRows()).toEqual(unchanged);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays what production did with $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.sql()).toBe(recording.runs[recorded.variant].v2.sql);

    await lesson.predict('Does not start');
    await lesson.run();

    expect(lesson.production()).toBe(recorded.status);
    expect(lesson.productionRows()).toEqual(recorded.rows);
    expect(lesson.testRows()).toEqual(['name city country', 'no rows']);
    expect(lesson.answer()).toContain(recorded.answer);
  });

  it('says whether the prediction was right', async () => {
    const lesson = await render();

    await lesson.predict('Does not start');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: production does not start.');

    await lesson.choose('fill');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.production()).toBe('Not started yet.');
    await lesson.predict('Starts, country empty');
    await lesson.run();
    expect(lesson.verdict()).toBe(
      'You said “Starts, country empty”. In fact production starts, with every country filled.',
    );
  });

  it('ends with a hidden solution made of the recorded file', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.format.sql]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('Does not start');
    expect(TestBed.inject(Progress).isDone('change-a-table-that-has-data')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('change-a-table-that-has-data')).toBe(true);
  });
});
