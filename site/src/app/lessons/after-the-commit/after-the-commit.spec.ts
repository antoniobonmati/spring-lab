import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { AfterTheCommit } from './after-the-commit';

async function render() {
  const fixture = TestBed.createComponent(AfterTheCommit);
  fixture.componentRef.setInput('slug', 'after-the-commit');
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
    way: () => host.querySelector<HTMLInputElement>('input[name="way"]:checked')?.value,
    choose: (way: string) => click(`input[name="way"][value="${way}"]`),
    predict: (rows: number) => click(`input[name="prediction"][value="${rows}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    steps: () => all('.steps li'),
    rows: () => [...all('.orders'), ...all('.notifications')],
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

const order = [
  "select nextval('purchase_seq')",
  'insert into purchase (item,id) values (?,?)',
  'COMMIT',
];
const nextId = "select nextval('notification_seq')";

// What the recording holds for each listener, written out.
const ways = [
  {
    way: 'save',
    rows: 0,
    wrong: 1,
    steps: [
      ...order,
      `${nextId} auto-commit`,
      'the listener: save() returned',
      'No insert into notification was ever sent.',
    ],
    why: 'a commit that had already happened',
    mark: 'notifications.save(new Notification(placed.item() + " is on its way"));',
  },
  {
    way: 'jdbc',
    rows: 1,
    wrong: 0,
    steps: [
      ...order,
      "insert into notification (id, text) values (nextval('notification_seq'), ?) auto-commit",
      'the listener: update() returned',
    ],
    why: 'committed by itself',
    mark: '.update();',
  },
  {
    way: 'newTransaction',
    rows: 1,
    wrong: 0,
    steps: [
      ...order,
      nextId,
      'the listener: save() returned',
      'insert into notification (text,id) values (?,?)',
      'COMMIT',
    ],
    why: 'a real transaction',
    mark: '@Transactional(propagation = Propagation.REQUIRES_NEW)',
  },
] as const;

describe('After the commit', () => {
  afterEach(() => localStorage.clear());

  it('starts on save() and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('save');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.rows()).toEqual(['?', '?']);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays the listener with $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.rows);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.rows}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.steps()).toEqual(recorded.steps);
    expect(lesson.rows()).toEqual(['1', String(recorded.rows)]);
    expect(lesson.code()).toEqual([recording.orders, recording[recorded.way]]);
    expect(lesson.marked()).toEqual(['events.publishEvent(new OrderPlaced(item));', recorded.mark]);
  });

  it.each(ways)('corrects a wrong prediction for $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.rows}.`);
  });

  it('asks for a new prediction when the listener changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    await lesson.choose('jdbc');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: make the row really be saved');
    expect(lesson.doneWhen()).toContain('notifications: 1');
    expect(lesson.solutionCode()).toEqual([
      recording.placed,
      recording.purchase,
      recording.notification,
      recording.purchases,
      recording.notifications,
      recording.orders,
      recording.newTransaction,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('after-the-commit')).toBe(false);

    await lesson.run();

    expect(progress.isDone('after-the-commit')).toBe(true);
  });
});
