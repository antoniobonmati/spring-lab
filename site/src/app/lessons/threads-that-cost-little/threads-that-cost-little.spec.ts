import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { ThreadsThatCostLittle } from './threads-that-cost-little';

async function render() {
  const fixture = TestBed.createComponent(ThreadsThatCostLittle);
  fixture.componentRef.setInput('slug', 'threads-that-cost-little');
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
    places: () => all('.places li'),
    thread: () => clean(host.querySelector('.thread-name')),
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
  {
    waits: 'database',
    threads: 'virtual',
    answer: 10,
    places: [
      'Waiting at the database 10',
      'Waiting for a database connection 290',
      'Waiting for a thread 0',
    ],
  },
  {
    waits: 'database',
    threads: 'platform',
    answer: 10,
    places: [
      'Waiting at the database 10',
      'Waiting for a database connection 190',
      'Waiting for a thread 100',
    ],
  },
  {
    waits: 'service',
    threads: 'virtual',
    answer: 300,
    places: ['Waiting at the other service 300', 'Waiting for a thread 0'],
  },
  {
    waits: 'service',
    threads: 'platform',
    answer: 200,
    places: ['Waiting at the other service 200', 'Waiting for a thread 100'],
  },
] as const;

describe('Threads that cost little', () => {
  afterEach(() => localStorage.clear());

  it('starts with virtual threads and the database, and no counts', async () => {
    const lesson = await render();

    expect(lesson.checked('waits')).toBe('database');
    expect(lesson.checked('threads')).toBe('virtual');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.places()).toEqual([
      'Waiting at the database ?',
      'Waiting for a database connection ?',
      'Waiting for a thread ?',
    ]);
    expect(lesson.thread()).toBe('');
    expect(lesson.result()).toBe('');
  });

  it.each(runs)('replays $waits on $threads threads', async (recorded) => {
    const lesson = await render();
    await lesson.choose('waits', recorded.waits);
    await lesson.choose('threads', recorded.threads);
    await lesson.predict(recorded.answer);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.answer} of the 300.`);
    expect(lesson.places()).toEqual([...recorded.places]);
    expect(lesson.thread()).toContain(recording.runs[recorded.waits][recorded.threads].thread);
    expect(lesson.marked()).toEqual([
      recorded.waits === 'database' ? 'jdbc.sql("select count(*) from orders")' : 'prices.get()',
    ]);
  });

  it('corrects a wrong prediction, and asks again when a setting changes', async () => {
    const lesson = await render();
    await lesson.predict(300);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 300. It is 10 of the 300.');

    await lesson.choose('threads', 'platform');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.result()).toBe('');
    expect(lesson.places()[0]).toBe('Waiting at the database ?');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.doneWhen()).toContain('VirtualThread');
    expect(lesson.solutionCode()).toEqual([recording.virtualThreads, recording.whoAmI]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(10);
    expect(progress.isDone('threads-that-cost-little')).toBe(false);

    await lesson.run();

    expect(progress.isDone('threads-that-cost-little')).toBe(true);
  });
});
