import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WriteYourOwnAspect } from './write-your-own-aspect';

async function render() {
  const fixture = TestBed.createComponent(WriteYourOwnAspect);
  fixture.componentRef.setInput('slug', 'write-your-own-aspect');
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
    setup: () => [checked('pointcut'), checked('place')],
    set: async (pointcut: string, place: string) => {
      await click(`input[name="pointcut"][value="${pointcut}"]`);
      await click(`input[name="place"][value="${place}"]`);
    },
    predict: (logged: number) => click(`input[name="prediction"][value="${logged}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    bean: () => clean(host.querySelector('.bean b')),
    calls: () => all('.call span'),
    // By row: method, class, interface; by column: @annotation, @within.
    table: () => all('tbody td'),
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

const unknown = ['?', '?', '?', '?', '?', '?'];
const proxied = 'a proxy';
const bare = 'your object, with no proxy';

// What the recording holds for each combination, written out, with the cell it fills.
const combinations = [
  {
    pointcut: 'annotation',
    place: 'method',
    logged: 1,
    cell: 0,
    bean: proxied,
    calls: ['logged', 'not logged'],
    why: 'matches a method that carries the annotation',
  },
  {
    pointcut: 'annotation',
    place: 'class',
    logged: 0,
    cell: 2,
    bean: bare,
    calls: ['not logged', 'not logged'],
    why: 'looks at methods, never at their class',
  },
  {
    pointcut: 'annotation',
    place: 'interface',
    logged: 0,
    cell: 4,
    bean: bare,
    calls: ['not logged', 'not logged'],
    why: 'does not inherit its annotations',
  },
  {
    pointcut: 'within',
    place: 'method',
    logged: 0,
    cell: 1,
    bean: bare,
    calls: ['not logged', 'not logged'],
    why: 'looks at the class, never at its methods',
  },
  {
    pointcut: 'within',
    place: 'class',
    logged: 2,
    cell: 3,
    bean: proxied,
    calls: ['logged', 'logged'],
    why: 'every method declared in a marked class',
  },
  {
    pointcut: 'within',
    place: 'interface',
    logged: 0,
    cell: 5,
    bean: bare,
    calls: ['not logged', 'not logged'],
    why: 'does not inherit its annotations',
  },
] as const;

describe('Write your own aspect', () => {
  afterEach(() => localStorage.clear());

  it('starts with @annotation and a marked class, and shows nothing of the run', async () => {
    const lesson = await render();

    expect(lesson.setup()).toEqual(['annotation', 'class']);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.bean()).toBe('?');
    expect(lesson.calls()).toEqual(['?', '?']);
    expect(lesson.table()).toEqual(unknown);
    expect(lesson.result()).toBe('');
  });

  it.each(combinations)('replays $pointcut with the mark on the $place', async (recorded) => {
    const lesson = await render();
    await lesson.set(recorded.pointcut, recorded.place);
    await lesson.predict(recorded.logged);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.logged}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.bean()).toBe(recorded.bean);
    expect(lesson.calls()).toEqual(recorded.calls);
    expect(lesson.table()).toEqual(
      unknown.map((value, cell) => (cell === recorded.cell ? `${recorded.logged}` : value)),
    );
    expect(lesson.code()).toEqual([
      recording[recorded.pointcut],
      recording[recorded.place],
      recording.logged,
    ]);
    expect(lesson.marked()).toEqual([`@${recorded.pointcut}`, '@Logged']);
  });

  it('keeps the filled cells and asks for a new prediction when the setup changes', async () => {
    const lesson = await render();
    await lesson.predict(2);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 2. It logged 0.');

    await lesson.set('within', 'class');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.bean()).toBe('?');
    expect(lesson.result()).toBe('');
    expect(lesson.table()).toEqual(['?', '?', '0', '?', '?', '?']);
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('on a method or on a class');
    expect(lesson.doneWhen()).toContain('Three lines are logged');
    expect(lesson.solutionCode()).toEqual([
      recording.logged,
      recording.both,
      recording.method,
      recording.class,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(2);
    expect(progress.isDone('write-your-own-aspect')).toBe(false);

    await lesson.run();

    expect(progress.isDone('write-your-own-aspect')).toBe(true);
  });
});
