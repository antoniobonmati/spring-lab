import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { RunItLater } from './run-it-later';

async function render() {
  const fixture = TestBed.createComponent(RunItLater);
  fixture.componentRef.setInput('slug', 'run-it-later');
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
    pool: () => host.querySelector<HTMLInputElement>('input[name="pool"]:checked')?.value,
    choose: (pool: string) => click(`input[name="pool"][value="${pool}"]`),
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    // The calls whose cell is in a state, by number.
    cells: (state: string) =>
      [...host.querySelectorAll(`.calls li[data-state="${state}"]`)].map((cell) =>
        Number.parseInt(clean(cell), 10),
      ),
    totals: () => all('.totals li'),
    threads: () => clean(host.querySelector('.thread-names')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    setup: () => clean(host.querySelector('[setup] app-code-sample')),
    marked: () => all('app-code-behind mark'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const orders = (from: number, to: number) =>
  Array.from({ length: to - from + 1 }, (_, index) => from + index);

describe('Run it later', () => {
  afterEach(() => localStorage.clear());

  it('starts with a hundred calls that have not been made', async () => {
    const lesson = await render();

    expect(lesson.pool()).toBe('nothing');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.cells('unknown')).toEqual(orders(1, 100));
    expect(lesson.totals()).toEqual(['Running ?', 'Waiting ?', 'Refused ?']);
    expect(lesson.threads()).toBe('');
    expect(lesson.result()).toBe('');
  });

  it.each(['nothing', 'maxSize'] as const)('replays eight threads with %s', async (pool) => {
    const lesson = await render();
    await lesson.choose(pool);
    await lesson.predict(8);
    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 8 run at the same time.');
    expect(lesson.cells('running')).toEqual(orders(1, 8));
    expect(lesson.cells('waiting')).toEqual(orders(9, 100));
    expect(lesson.cells('refused')).toEqual([]);
    expect(lesson.totals()).toEqual(['Running 8', 'Waiting 92', 'Refused 0']);
    expect(lesson.threads()).toContain('task-1 to task-8');
  });

  it('replays the bounded queue, where a later call runs before an earlier one', async () => {
    const lesson = await render();
    await lesson.choose('maxSizeAndQueue');
    await lesson.predict(8);
    await lesson.run();

    expect(lesson.verdict()).toBe('You said 8. In fact 50 run at the same time.');
    expect(lesson.cells('running')).toEqual([...orders(1, 8), ...orders(19, 60)]);
    expect(lesson.cells('waiting')).toEqual(orders(9, 18));
    expect(lesson.cells('refused')).toEqual(orders(61, 100));
    expect(lesson.totals()).toEqual(['Running 50', 'Waiting 10', 'Refused 40']);
    expect(lesson.threads()).toContain('task-1 to task-50');
  });

  it('shows the settings of the run, and asks again when they change', async () => {
    const lesson = await render();
    expect(lesson.setup()).toBe('# nothing about the pool');
    await lesson.predict(8);
    await lesson.run();

    await lesson.choose('maxSizeAndQueue');

    expect(lesson.setup()).toContain('spring.task.execution.pool.queue-capacity=10');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.result()).toBe('');
    expect(lesson.cells('running')).toEqual([]);
    expect(lesson.marked()).toEqual(['@Async', '@EnableAsync']);
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.doneWhen()).toContain('mail 5 refused');
    expect(lesson.solutionCode()).toEqual([
      recording.smallPool,
      recording.app,
      recording.welcome,
      recording.signUps,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(8);
    expect(progress.isDone('run-it-later')).toBe(false);

    await lesson.run();

    expect(progress.isDone('run-it-later')).toBe(true);
  });
});
