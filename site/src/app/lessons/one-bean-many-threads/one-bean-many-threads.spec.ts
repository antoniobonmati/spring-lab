import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OneBeanManyThreads } from './one-bean-many-threads';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(OneBeanManyThreads);
  fixture.componentRef.setInput('slug', 'one-bean-many-threads');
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
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    // Each step: whose column it is in, what it says, and whether the lock was held.
    steps: () =>
      [...host.querySelectorAll('.steps li:not(.unknown)')].map((step) => [
        step.getAttribute('data-who'),
        clean(step.querySelector('.does')),
        step.querySelector('.held') !== null,
      ]),
    told: () => all('.told'),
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
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

describe('One bean, many threads', () => {
  afterEach(() => localStorage.clear());

  it('shows the two calls and nothing of the run before it', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('synchronizedMethod');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.told()).toEqual(['Ana is told: ?', 'Ben is told: ?', 'Tickets sold: ?']);
    expect(lesson.result()).toBe('');
  });

  it('replays two tickets for one seat, with the lock already free at the commit', async () => {
    const lesson = await render();
    await lesson.predict(2);
    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 2 are told yes.');
    expect(lesson.steps()).toHaveLength(recording.runs.synchronizedMethod.steps.length);
    expect(lesson.steps().slice(4, 8)).toEqual([
      ['Ben', 'begins a transaction', false],
      ['Ben', 'reads: 1 free', true],
      ['Ben', 'waits for the row Ana has changed', false],
      ['Ana', 'commits', false],
    ]);
    expect(lesson.told()).toEqual(['Ana is told: yes', 'Ben is told: yes', 'Tickets sold: 2']);
  });

  it('replays one ticket when the lock is around the transaction', async () => {
    const lesson = await render();
    await lesson.choose('lockAround');
    await lesson.predict(2);
    await lesson.run();

    expect(lesson.verdict()).toBe('You said 2. Only 1 is told yes.');
    expect(lesson.steps().slice(4, 8)).toEqual([
      ['Ben', 'waits to enter book()', false],
      ['Ana', 'commits', true],
      ['Ben', 'begins a transaction', true],
      ['Ben', 'reads: 0 free', true],
    ]);
    expect(lesson.told()).toEqual(['Ana is told: yes', 'Ben is told: no', 'Tickets sold: 1']);
  });

  it('replays one ticket, with no lock at all, when the database decides', async () => {
    const lesson = await render();
    await lesson.choose('database');
    await lesson.predict(1);
    await lesson.run();

    expect(lesson.verdict()).toBe('Right: only 1 is told yes.');
    expect(lesson.steps().some(([, , held]) => held)).toBe(false);
    expect(lesson.told()).toEqual(['Ana is told: yes', 'Ben is told: no', 'Tickets sold: 1']);
  });

  it('asks again when the way changes', async () => {
    const lesson = await render();
    await lesson.predict(2);
    await lesson.run();
    await lesson.choose('database');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('shows the recorded code, marked', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.synchronizedMethod,
      recording.lockAround,
      recording.database,
      recording.schema,
    ]);
    expect(lesson.marked()).toEqual([
      'public synchronized boolean book(String who)',
      'return transaction.execute(status -> {',
      'where id = 1 and free > 0',
    ]);
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.doneWhen()).toContain('redeemed by 1 of 2 threads');
    expect(lesson.solutionCode()).toEqual([
      recording.couponSchema,
      recording.coupons,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(2);
    expect(progress.isDone('one-bean-many-threads')).toBe(false);

    await lesson.run();

    expect(progress.isDone('one-bean-many-threads')).toBe(true);
  });
});
