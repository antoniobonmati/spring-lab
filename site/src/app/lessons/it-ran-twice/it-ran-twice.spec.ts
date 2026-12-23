import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ItRanTwice } from './it-ran-twice';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(ItRanTwice);
  fixture.componentRef.setInput('slug', 'it-ran-twice');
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
    checked: (name: string) =>
      host.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value,
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    steps: () => all('.timeline li:not(.unknown)'),
    inbox: () => all('.inbox li'),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    marked: () => all('app-code-behind mark'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const runs = [
  { job: 'everyCopy', fires: 'meanwhile', reports: 2 },
  { job: 'everyCopy', fires: 'after', reports: 2 },
  { job: 'lock', fires: 'meanwhile', reports: 1 },
  { job: 'lock', fires: 'after', reports: 2 },
  { job: 'claim', fires: 'meanwhile', reports: 1 },
  { job: 'claim', fires: 'after', reports: 1 },
] as const;

describe('It ran twice', () => {
  afterEach(() => localStorage.clear());

  it('starts with the lock and a late second copy, and an empty inbox', async () => {
    const lesson = await render();

    expect(lesson.checked('job')).toBe('lock');
    expect(lesson.checked('fires')).toBe('after');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.inbox()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it.each(runs)('replays $job when copy B fires $fires', async (recorded) => {
    const lesson = await render();
    await lesson.choose('job', recorded.job);
    await lesson.choose('fires', recorded.fires);
    await lesson.predict(recorded.reports);
    await lesson.run();

    const count = recorded.reports === 1 ? '1 report is sent' : '2 reports are sent';
    expect(lesson.verdict()).toBe(`Right: ${count}.`);
    expect(lesson.steps()).toHaveLength(recording.runs[recorded.job][recorded.fires].steps.length);
    expect(lesson.inbox()).toEqual(
      ['Nightly report, from copy A', 'Nightly report, from copy B'].slice(0, recorded.reports),
    );
  });

  it('shows B getting the lock that A has just given back', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    expect(lesson.verdict()).toBe('You said 1. In fact 2 reports are sent.');
    expect(lesson.steps().slice(3, 8)).toEqual([
      'A commits: the lock is free again',
      'A the method returns',
      'B its timer fires',
      'B asks for the lock',
      'B sends the report',
    ]);
    expect(lesson.marked()).toContain('pg_try_advisory_xact_lock(42)');
  });

  it('asks again when a setting changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();
    await lesson.choose('job', 'claim');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.doneWhen()).toContain('report sent');
    expect(lesson.solutionCode()).toEqual([recording.schema, recording.app, recording.report]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(2);
    expect(progress.isDone('it-ran-twice')).toBe(false);

    await lesson.run();

    expect(progress.isDone('it-ran-twice')).toBe(true);
  });
});
