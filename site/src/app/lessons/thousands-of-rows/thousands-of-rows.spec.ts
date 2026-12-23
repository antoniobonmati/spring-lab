import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { ThousandsOfRows } from './thousands-of-rows';

async function render() {
  const fixture = TestBed.createComponent(ThousandsOfRows);
  fixture.componentRef.setInput('slug', 'thousands-of-rows');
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
    ids: () => checked('ids'),
    loop: () => checked('loop'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (calls: number) => click(`input[name="prediction"][value="${calls}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    calls: () => clean(host.querySelector('.calls output')),
    held: () => clean(host.querySelector('.held b')),
    flushes: () => clean(host.querySelector('.flushes b')),
    // Each statement as how often it was sent, its first word and the rows of each call.
    sent: () =>
      [...host.querySelectorAll('.sent li')].map((li) => [
        clean(li.querySelector('b')),
        clean(li.querySelector('code')).split(' ')[0],
        clean(li.querySelector('span')),
      ]),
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

const batches = ['× 100', 'insert', '50 rows each'];

// What the recording holds for each kind of id, written out.
const kinds = [
  {
    ids: 'identity',
    calls: 5000,
    sent: [['× 5,000', 'insert', '1 row each']],
    why: 'does not batch them',
    mark: '@GeneratedValue(strategy = GenerationType.IDENTITY)',
  },
  {
    ids: 'sequence',
    calls: 201,
    sent: [['× 101', 'select', '1 row each'], batches],
    why: '50 ids in one call',
    mark: '@GeneratedValue(strategy = GenerationType.SEQUENCE)',
  },
  {
    ids: 'assigned',
    calls: 5100,
    sent: [['× 5,000', 'select', '1 row each'], batches],
    why: 'one select for each row',
    mark: 'private Long id;',
  },
] as const;

const loops = [
  { loop: 'saveAll', held: '5,000', flushes: '1', mark: 'products.saveAll(rows);' },
  { loop: 'chunks', held: '50', flushes: '100', mark: 'entities.clear();' },
] as const;

const setups = kinds.flatMap((kind) => loops.map((loop) => ({ ...kind, ...loop, kind, loop })));

describe('Thousands of rows', () => {
  afterEach(() => localStorage.clear());

  it('starts with identity and one saveAll, and shows no count before the run', async () => {
    const lesson = await render();

    expect(lesson.ids()).toBe('identity');
    expect(lesson.loop()).toBe('saveAll');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.calls()).toBe('?');
    expect(lesson.held()).toBe('?');
    expect(lesson.sent()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it.each(setups)('replays $ids ids with $loop.loop', async ({ kind, loop }) => {
    const lesson = await render();
    await lesson.choose('ids', kind.ids);
    await lesson.choose('loop', loop.loop);
    await lesson.predict(kind.calls);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${kind.calls.toLocaleString('en')}.`);
    expect(lesson.result()).toContain(kind.why);
    expect(lesson.calls()).toBe(kind.calls.toLocaleString('en'));
    expect(lesson.held()).toBe(loop.held);
    expect(lesson.flushes()).toBe(loop.flushes);
    expect(lesson.sent()).toEqual(kind.sent);
    expect(lesson.code()).toEqual([recording.importer, recording[kind.ids]]);
    expect(lesson.marked()).toEqual([loop.mark, kind.mark]);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict(100);
    await lesson.run();

    expect(lesson.verdict()).toBe('You said 100. It was 5,000.');
  });

  it.each([
    ['ids', 'sequence'],
    ['loop', 'chunks'],
  ])('asks for a new prediction when the %s change', async (name, value) => {
    const lesson = await render();
    await lesson.predict(5000);
    await lesson.run();

    await lesson.choose(name, value);

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.calls()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: get rid of the selects');
    expect(lesson.doneWhen()).toContain('20 JDBC batches and 0 JDBC statements');
    expect(lesson.solutionCode()).toEqual([
      recording.properties,
      recording.ticket,
      recording.ticketRepository,
      recording.ticketImport,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(100);
    expect(progress.isDone('thousands-of-rows')).toBe(false);

    await lesson.run();

    expect(progress.isDone('thousands-of-rows')).toBe(true);
  });
});
