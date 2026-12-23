import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhatCanAnotherTransactionSee } from './what-can-another-transaction-see';

async function render() {
  const fixture = TestBed.createComponent(WhatCanAnotherTransactionSee);
  fixture.componentRef.setInput('slug', 'what-can-another-transaction-see');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const checked = (name: string) =>
    host.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value;
  return {
    level: () => checked('level'),
    moment: () => checked('moment'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (reads: string) => click(`input[name="prediction"][value="${reads}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    // Each row of the timeline: who, what, the committed price and what the query read.
    rows: () =>
      [...host.querySelectorAll('tbody tr')].map((row) =>
        [...row.querySelectorAll('.who, code, td')].map(clean).join(' | '),
      ),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    marked: () => all('app-code-behind mark'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const select = 'select price from product where id = 1';
const update = 'update product set price = 12 where id = 1';

/** The rows the page must show, for each moment the other transaction writes. */
const begin = (isolation: string) => `you | begin, ${isolation} | 10 | `;
const rows = {
  BEFORE_FIRST_READ: (isolation: string) => [
    begin(isolation),
    `other | ${update} | 10 | `,
    'other | commit | 12 | ',
    `you | ${select} | 12 | 12`,
    `you | ${select} | 12 | 12`,
    'you | commit | 12 | ',
  ],
  BETWEEN_READS: (isolation: string, second: number) => [
    begin(isolation),
    `you | ${select} | 10 | 10`,
    `other | ${update} | 10 | `,
    'other | commit | 12 | ',
    `you | ${select} | 12 | ${second}`,
    'you | commit | 12 | ',
  ],
  NOT_COMMITTED: (isolation: string) => [
    begin(isolation),
    `you | ${select} | 10 | 10`,
    `other | ${update} | 10 | `,
    `you | ${select} | 10 | 10`,
    'you | commit | 10 | ',
    'other | commit | 12 | ',
  ],
};

const levels = [
  { level: 'readUncommitted', isolation: 'ISOLATION_READ_UNCOMMITTED', between: 12 },
  { level: 'byDefault', isolation: 'ISOLATION_DEFAULT', between: 12 },
  { level: 'repeatableRead', isolation: 'ISOLATION_REPEATABLE_READ', between: 10 },
] as const;

const cases = levels.flatMap(({ level, isolation, between }) => [
  {
    level,
    moment: 'BEFORE_FIRST_READ',
    reads: '12, then 12',
    rows: rows.BEFORE_FIRST_READ(isolation),
    why: 'before your first query',
  },
  {
    level,
    moment: 'BETWEEN_READS',
    reads: `10, then ${between}`,
    rows: rows.BETWEEN_READS(isolation, between),
    why: between === 10 ? 'snapshot' : 'when it started',
  },
  {
    level,
    moment: 'NOT_COMMITTED',
    reads: '10, then 10',
    rows: rows.NOT_COMMITTED(isolation),
    why: 'not committed',
  },
]);

describe('What can another transaction see?', () => {
  afterEach(() => localStorage.clear());

  it('starts on the default level, between the reads, with an empty timeline', async () => {
    const lesson = await render();

    expect(lesson.level()).toBe('byDefault');
    expect(lesson.moment()).toBe('BETWEEN_READS');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.rows()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it.each(cases)('replays $level with the other writing $moment', async (recorded) => {
    const lesson = await render();
    await lesson.choose('level', recorded.level);
    await lesson.choose('moment', recorded.moment);
    await lesson.predict(recorded.reads);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.reads}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.rows()).toEqual(recorded.rows);
    expect(lesson.code()).toEqual([recording[recorded.level], recording.other]);
    expect(lesson.marked()).toHaveLength(1);
    expect(lesson.marked()[0]).toContain('@Transactional');
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict('10, then 10');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said 10, then 10. It was 10, then 12.');
  });

  it.each([
    ['level', 'repeatableRead'],
    ['moment', 'NOT_COMMITTED'],
  ])('asks for a new prediction when the %s changes', async (name, value) => {
    const lesson = await render();
    await lesson.predict('10, then 12');
    await lesson.run();

    await lesson.choose(name, value);

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.rows()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: make the two totals agree');
    expect(lesson.doneWhen()).toContain('total 10, then 10');
    expect(lesson.solutionCode()).toEqual([
      recording.schema,
      recording.till,
      recording.report,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('12, then 12');
    expect(progress.isDone('what-can-another-transaction-see')).toBe(false);

    await lesson.run();

    expect(progress.isDone('what-can-another-transaction-see')).toBe(true);
  });
});
