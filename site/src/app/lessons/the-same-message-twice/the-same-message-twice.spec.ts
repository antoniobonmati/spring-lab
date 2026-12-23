import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { TheSameMessageTwice } from './the-same-message-twice';

async function render() {
  const fixture = TestBed.createComponent(TheSameMessageTwice);
  fixture.componentRef.setInput('slug', 'the-same-message-twice');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const deliveries = () => [...host.querySelectorAll('.delivery')];
  return {
    way: () => host.querySelector<HTMLInputElement>('input[name="memory"]:checked')?.value,
    choose: (way: string) => click(`input[name="memory"][value="${way}"]`),
    predict: (points: number) => click(`input[name="prediction"][value="${points}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    statements: () => deliveries().map((d) => [...d.querySelectorAll('li')].map(clean)),
    ends: () => deliveries().map((d) => clean(d.querySelector('.end'))),
    points: () => deliveries().map((d) => clean(d.querySelector('.points'))),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const next = 'select id, customer, points from message where not done order by id limit 1';
const add = 'update account set points = points + ? where customer = ?';
const lookUp = 'select h1_0.id from handled h1_0 where h1_0.id=?';
const claim = 'insert into handled (id) values (?) on conflict do nothing';
const done = 'update message set done = true where id = ?';

// What the recording holds for each consumer, written out.
const ways = [
  {
    way: 'save',
    points: 20,
    wrong: 10,
    statements: [
      [next, lookUp, add, 'insert into handled (id) values (?)', 'COMMIT'],
      [next, lookUp, add, 'COMMIT', done],
    ],
    why: 'had nothing to change',
  },
  {
    way: 'insert',
    points: 10,
    wrong: 20,
    statements: [
      [next, claim, add, 'COMMIT'],
      [next, claim, 'COMMIT', done],
    ],
    why: 'writes no row',
  },
  {
    way: 'none',
    points: 20,
    wrong: 10,
    statements: [
      [next, add, 'COMMIT'],
      [next, add, 'COMMIT', done],
    ],
    why: 'nobody said so',
  },
] as const;

describe('The same message twice', () => {
  afterEach(() => localStorage.clear());

  it('starts on save() and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('save');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.statements()).toEqual([[], []]);
    expect(lesson.points()).toEqual(['Ana: ? points', 'Ana: ? points']);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays two deliveries with $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.points);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.points}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.statements()).toEqual(recorded.statements);
    expect(lesson.ends()).toEqual([
      'Stopped here. The queue was never told.',
      'Done. The queue was told.',
    ]);
    expect(lesson.points()).toEqual(['Ana: 10 points', `Ana: ${recorded.points} points`]);
    expect(lesson.code()).toEqual([recording.delivery, recording[recorded.way], recording.mailbox]);
  });

  it.each(ways)('corrects a wrong prediction for $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.points}.`);
  });

  it('asks for a new prediction when the consumer changes', async () => {
    const lesson = await render();
    await lesson.predict(10);
    await lesson.run();

    await lesson.choose('insert');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.statements()).toEqual([[], []]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('hands it the same message twice');
    expect(lesson.doneWhen()).toContain('points: 10');
    expect(lesson.solutionCode()).toEqual([
      recording.schema,
      recording.message,
      recording.interface,
      recording.insert,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(10);
    expect(progress.isDone('the-same-message-twice')).toBe(false);

    await lesson.run();

    expect(progress.isDone('the-same-message-twice')).toBe(true);
  });
});
