import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { ATransactionInsideAnother } from './a-transaction-inside-another';

async function render() {
  const fixture = TestBed.createComponent(ATransactionInsideAnother);
  fixture.componentRef.setInput('slug', 'a-transaction-inside-another');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    add: () => host.querySelector<HTMLInputElement>('input[name="add"]:checked')?.value,
    choose: (add: string) => click(`input[name="add"][value="${add}"]`),
    predict: (saved: string) => click(`input[name="prediction"][value="${saved}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    // Each step as the connection it happened on and what it says.
    steps: () =>
      [...host.querySelectorAll('.steps li')].map(
        (step) => `${step.getAttribute('data-connection')} ${clean(step)}`,
      ),
    rows: () => [...all('.orders'), ...all('.points')],
    caller: () => clean(host.querySelector('.caller')),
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

const order = 'insert into orders (item) values (?)';
const point = 'insert into points (reason) values (?)';
const begin = '1 begin Orders.place';
const caught = '1 your catch: no points this time: points are down';

// What the recording holds for each kind of add(), written out.
const kinds = [
  {
    add: 'plain',
    saved: 'both rows',
    wrong: 'nothing',
    steps: [begin, `1 ${order}`, `1 ${point}`, caught, '1 commit'],
    rows: ['1', '1'],
    caller: 'place() returned normally.',
    why: 'had no transaction of its own',
    mark: '',
  },
  {
    add: 'required',
    saved: 'nothing',
    wrong: 'only the order',
    steps: [
      begin,
      `1 ${order}`,
      '1 add() joins this transaction',
      `1 ${point}`,
      '1 marked rollback-only',
      caught,
      '1 commit asked for, and refused: it is marked',
      '1 rollback',
    ],
    rows: ['0', '0'],
    caller: 'The caller of place() got UnexpectedRollbackException.',
    why: 'marked the whole one',
    mark: '@Transactional // propagation = REQUIRED, the default',
  },
  {
    add: 'requiresNew',
    saved: 'only the order',
    wrong: 'nothing',
    steps: [
      begin,
      `1 ${order}`,
      '2 begin RequiresNewPoints.add',
      `2 ${point}`,
      '2 rollback',
      caught,
      '1 commit',
    ],
    rows: ['1', '0'],
    caller: 'place() returned normally.',
    why: 'on a second connection',
    mark: '@Transactional(propagation = Propagation.REQUIRES_NEW)',
  },
  {
    add: 'nested',
    saved: 'only the order',
    wrong: 'both rows',
    steps: [
      begin,
      `1 ${order}`,
      '1 savepoint',
      `1 ${point}`,
      '1 roll back to the savepoint',
      caught,
      '1 commit',
    ],
    rows: ['1', '0'],
    caller: 'place() returned normally.',
    why: 'savepoint on the same connection',
    mark: '@Transactional(propagation = Propagation.NESTED)',
  },
] as const;

describe('A transaction inside another', () => {
  afterEach(() => localStorage.clear());

  it('starts on REQUIRED and shows no step before the run', async () => {
    const lesson = await render();

    expect(lesson.add()).toBe('required');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.rows()).toEqual(['?', '?']);
    expect(lesson.caller()).toBe('');
    expect(lesson.result()).toBe('');
  });

  it.each(kinds)('replays place() with a $add add()', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.add);
    await lesson.predict(recorded.saved);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.saved}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.steps()).toEqual(recorded.steps);
    expect(lesson.rows()).toEqual(recorded.rows);
    expect(lesson.caller()).toBe(recorded.caller);
    expect(lesson.code()).toEqual([
      recording.orders,
      recording[recorded.add],
      recording.runs[recorded.add].log.join('\n'),
    ]);
    expect(lesson.marked()).toEqual([
      'catch (IllegalStateException failure)',
      ...(recorded.mark ? [recorded.mark] : []),
    ]);
  });

  it.each(kinds)('corrects a wrong prediction for a $add add()', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.add);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.saved}.`);
  });

  it('asks for a new prediction when add() changes', async () => {
    const lesson = await render();
    await lesson.predict('nothing');
    await lesson.run();

    await lesson.choose('nested');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: keep the order');
    expect(lesson.doneWhen()).toContain('orders 1, points 0');
    expect(lesson.solutionCode()).toEqual([
      recording.schema,
      recording.points,
      recording.nested,
      recording.orders,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('nothing');
    expect(progress.isDone('a-transaction-inside-another')).toBe(false);

    await lesson.run();

    expect(progress.isDone('a-transaction-inside-another')).toBe(true);
  });
});
