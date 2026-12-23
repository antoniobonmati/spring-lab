import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhoWaitsForWhom } from './who-waits-for-whom';

async function render() {
  const fixture = TestBed.createComponent(WhoWaitsForWhom);
  fixture.componentRef.setInput('slug', 'who-waits-for-whom');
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
    hold: () => checked('hold'),
    act: () => checked('act'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (outcome: string) => click(`input[name="prediction"][value="${outcome}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    // The table of pairs, row by row.
    pairs: () =>
      [...host.querySelectorAll('tbody tr')].map((row) =>
        [...row.querySelectorAll('td')].map(clean),
      ),
    lock: () => clean(host.querySelector('.lock')),
    waited: () => clean(host.querySelector('.waited')),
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

const holds = [
  {
    hold: 'UPDATE',
    row: 0,
    lock: 'No Key Update',
    mark: `case UPDATE -> jdbc.sql("update author set name = 'Ann' where id = 1").update();`,
  },
  {
    hold: 'FOR_UPDATE',
    row: 1,
    lock: 'For Update',
    mark: 'case FOR_UPDATE -> jdbc.sql("select name from author where id = 1 for update")',
  },
  {
    hold: 'PESSIMISTIC_WRITE',
    row: 2,
    lock: 'For No Key Update',
    mark: 'case PESSIMISTIC_WRITE -> authors.findWithLockById(1).orElseThrow();',
  },
] as const;

const acts = [
  { act: 'READ', column: 0, mark: 'case READ ->' },
  { act: 'UPDATE', column: 1, mark: 'case UPDATE ->' },
  { act: 'INSERT_BOOK', column: 2, mark: 'case INSERT_BOOK ->' },
] as const;

/** Who waits, for the holds in their order and then the acts in theirs. */
const waits = [
  [false, true, false],
  [false, true, true],
  [false, true, false],
];

const pairs = holds.flatMap((hold) => acts.map((act) => ({ ...hold, ...act, first: hold })));

describe('Who waits for whom?', () => {
  afterEach(() => localStorage.clear());

  it('starts with every pair unknown', async () => {
    const lesson = await render();

    expect(lesson.hold()).toBe('UPDATE');
    expect(lesson.act()).toBe('INSERT_BOOK');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.pairs()).toEqual(Array(3).fill(['?', '?', '?']));
    expect(lesson.lock()).toBe('');
    expect(lesson.result()).toBe('');
  });

  it.each(pairs)('replays $hold against $act', async (recorded) => {
    const lesson = await render();
    const does = waits[recorded.row][recorded.column] ? 'it waits' : 'it goes on';
    await lesson.choose('hold', recorded.hold);
    await lesson.choose('act', recorded.act);
    await lesson.predict(does);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${does}.`);
    expect(lesson.pairs()[recorded.row][recorded.column]).toBe(does);
    expect(
      lesson
        .pairs()
        .flat()
        .filter((cell) => cell !== '?'),
    ).toHaveLength(1);
    expect(lesson.lock()).toContain(recorded.lock);
    expect(lesson.lock()).toContain(recording.runs[recorded.hold][recorded.act].statement);
    expect(lesson.waited()).toBe(
      does === 'it waits'
        ? 'The second waited for a ShareLock on transactionid: until the first had ended.'
        : 'The second finished while the first was still open.',
    );
    expect(lesson.code().slice(0, 2)).toEqual([recording.first, recording.second]);
    expect(lesson.marked()).toContain(recorded.first.mark);
    expect(lesson.marked()).toContain(acts[recorded.column].mark);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict('it waits');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said it waits. In fact it goes on.');
  });

  it('keeps the pairs already run, and asks again for another', async () => {
    const lesson = await render();
    await lesson.predict('it goes on');
    await lesson.run();

    await lesson.choose('hold', 'FOR_UPDATE');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.lock()).toBe('');
    expect(lesson.result()).toBe('');
    expect(lesson.pairs()[0]).toEqual(['?', '?', 'it goes on']);

    await lesson.predict('it waits');
    await lesson.run();

    expect(lesson.pairs().slice(0, 2)).toEqual([
      ['?', '?', 'it goes on'],
      ['?', '?', 'it waits'],
    ]);
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: let books be added');
    expect(lesson.doneWhen()).toContain('book added while the author is locked');
    expect(lesson.solutionCode()).toEqual([
      recording.schema,
      recording.author,
      recording.repository,
      recording.lockedAuthor,
      recording.newBook,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('it waits');
    expect(progress.isDone('who-waits-for-whom')).toBe(false);

    await lesson.run();

    expect(progress.isDone('who-waits-for-whom')).toBe(true);
  });
});
