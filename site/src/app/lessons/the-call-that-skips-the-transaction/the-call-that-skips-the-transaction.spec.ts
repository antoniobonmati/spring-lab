import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { TheCallThatSkipsTheTransaction } from './the-call-that-skips-the-transaction';

async function render() {
  const fixture = TestBed.createComponent(TheCallThatSkipsTheTransaction);
  fixture.componentRef.setInput('slug', 'the-call-that-skips-the-transaction');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  // A box as its name, outcome and what it holds directly.
  const box = (tx: Element) => [
    clean(tx.querySelector(':scope > .name')),
    tx.getAttribute('data-outcome'),
    [...tx.querySelectorAll(':scope > .sql')].map((sql) => clean(sql).split(' (')[0]),
  ];
  return {
    way: () => host.querySelector<HTMLInputElement>('input[name="way"]:checked')?.value,
    choose: (way: string) => click(`input[name="way"][value="${way}"]`),
    predict: (rows: number) => click(`input[name="prediction"][value="${rows}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    boxes: () => [...host.querySelectorAll('div.tx')].map(box),
    rows: () => [...all('.orders'), ...all('.audit')],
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
    solutionMarks: () => all('app-build-it mark'),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const order = 'insert into orders';
const audit = 'insert into audit';

// What the recording holds for each way, written out.
const ways = [
  {
    way: 'direct',
    rows: 0,
    wrong: 1,
    boxes: [['OrderService.place', 'rollback', [order, audit]]],
    tables: ['0', '0'],
    why: 'nobody read it',
    mark: 'audit(item);',
  },
  {
    way: 'self',
    rows: 1,
    wrong: 0,
    boxes: [
      ['OrderService.place', 'rollback', [order]],
      ['OrderService.audit', 'commit', [audit]],
    ],
    tables: ['0', '1'],
    why: 'self is the proxy',
    mark: 'self.audit(item);',
  },
] as const;

describe('The call that skips the transaction', () => {
  afterEach(() => localStorage.clear());

  it('starts on the call on this and shows no transaction before the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('direct');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.boxes()).toEqual([]);
    expect(lesson.rows()).toEqual(['?', '?']);
    expect(lesson.code()).toEqual([recording.direct]);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays the call with $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.rows);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.rows}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.boxes()).toEqual(recorded.boxes);
    expect(lesson.rows()).toEqual(recorded.tables);
    expect(lesson.code()).toEqual([
      recording[recorded.way],
      recording.runs[recorded.way].log.join('\n'),
    ]);
    expect(lesson.marked()).toEqual([recorded.mark]);
  });

  it.each(ways)('corrects a wrong prediction for $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    const there = recorded.rows === 1 ? 'is' : 'are';
    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. There ${there} ${recorded.rows}.`);
  });

  it('asks for a new prediction when the way changes', async () => {
    const lesson = await render();
    await lesson.predict(0);
    await lesson.run();

    await lesson.choose('self');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.boxes()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: make the call pass through the proxy');
    expect(lesson.doneWhen()).toContain('audit lines: 0');
    expect(lesson.doneWhen()).toContain('audit lines: 1');
    expect(lesson.solutionCode()).toEqual([recording.schema, recording.self, recording.runner]);
    expect(lesson.solutionMarks()).toEqual(['@Lazy OrderService self']);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('the-call-that-skips-the-transaction')).toBe(false);

    await lesson.run();

    expect(progress.isDone('the-call-that-skips-the-transaction')).toBe(true);
  });
});
