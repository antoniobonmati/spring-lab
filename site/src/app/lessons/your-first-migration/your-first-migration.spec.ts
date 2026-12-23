import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { YourFirstMigration } from './your-first-migration';

async function render() {
  const fixture = TestBed.createComponent(YourFirstMigration);
  fixture.componentRef.setInput('slug', 'your-first-migration');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const run = () => host.querySelector<HTMLButtonElement>('.run');
  return {
    host,
    choose: (change: string) => click(`input[name="variant"][value="${change}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => run()?.disabled,
    changed: () => clean(host.querySelector('[setup] figure')),
    changedMark: () => all('[setup] mark'),
    status: () => clean(host.querySelector('.status')),
    files: () => all('.files li'),
    history: () =>
      [...host.querySelectorAll<HTMLTableRowElement>('.history tbody tr')].map((row) =>
        [...row.cells].map(clean).join(' '),
      ),
    columns: () => all('.columns li'),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solution: () => host.querySelector<HTMLDetailsElement>('app-build-it details'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
    openSolution: () => click('app-build-it summary'),
  };
}

const V1 = 'V1__create_product.sql';
const stops = 'Migration checksum mismatch for migration version 1';

const changes = [
  {
    change: 'columnInV1',
    mark: 'price numeric(10, 2)',
    status: `The application did not start. ${stops}`,
    files: [`${V1} Changed since it ran`],
    history: ['1 create product yes'],
    columns: ['id', 'name'],
    answer: 'The price column was never created.',
  },
  {
    change: 'commentInV1',
    mark: 'The products of the shop.',
    status: `The application did not start. ${stops}`,
    files: [`${V1} Changed since it ran`],
    history: ['1 create product yes'],
    columns: ['id', 'name'],
    answer: 'The checksum covers the whole file',
  },
  {
    change: 'newFile',
    mark: 'add column price numeric(10, 2)',
    status: 'The application started.',
    files: [`${V1} Already ran, skipped`, 'V2__add_price.sql Ran now'],
    history: ['1 create product yes', '2 add price yes'],
    columns: ['id', 'name', 'price'],
    answer: 'Version 2 was new',
  },
];

describe('Your first migration', () => {
  afterEach(() => localStorage.clear());

  it('shows the database as it was, and asks for a prediction before it runs', async () => {
    const lesson = await render();

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.status()).toBe('Not restarted yet.');
    expect(lesson.files()).toEqual([`${V1} ?`]);
    expect(lesson.history()).toEqual(['1 create product yes']);
    expect(lesson.columns()).toEqual(['id', 'name']);
    expect(lesson.answer()).toBe('');
  });

  it.each(changes)('replays the recorded restart after $change', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.change);
    expect(lesson.changedMark()).toEqual([recorded.mark]);

    await lesson.predict('Starts, same table');
    await lesson.run();

    expect(lesson.status()).toBe(recorded.status);
    expect(lesson.files()).toEqual(recorded.files);
    expect(lesson.history()).toEqual(recorded.history);
    expect(lesson.columns()).toEqual(recorded.columns);
    expect(lesson.answer()).toContain(recorded.answer);
  });

  it('says whether the prediction was right', async () => {
    const lesson = await render();

    await lesson.predict('Does not start');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: it does not start.');

    await lesson.predict('Starts, new column');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “Starts, new column”. In fact it does not start.');
  });

  it('asks for a new prediction when the change changes', async () => {
    const lesson = await render();
    await lesson.predict('Does not start');
    await lesson.run();

    await lesson.choose('newFile');

    expect(lesson.changed()).toContain('V2__add_price.sql');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.status()).toBe('Not restarted yet.');
    expect(lesson.files()).toEqual([`${V1} ?`, 'V2__add_price.sql ?']);
    expect(lesson.history()).toEqual(['1 create product yes']);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solution()?.open).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.book.sql, recording.author.sql]);
    await lesson.openSolution();
    expect(TestBed.inject(Progress).isDone('your-first-migration')).toBe(false);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('Does not start');
    expect(TestBed.inject(Progress).isDone('your-first-migration')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('your-first-migration')).toBe(true);
  });
});
