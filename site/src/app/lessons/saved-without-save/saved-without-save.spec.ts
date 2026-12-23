import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { SavedWithoutSave } from './saved-without-save';

async function render() {
  const fixture = TestBed.createComponent(SavedWithoutSave);
  fixture.componentRef.setInput('slug', 'saved-without-save');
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
  const verbs = (tx: Element, selector: string) =>
    [...tx.querySelectorAll(selector)].map((sql) => clean(sql).split(' ')[0]);
  return {
    method: () => checked('method'),
    view: () => checked('view'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (price: number) => click(`input[name="prediction"][value="${price}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    price: () => clean(host.querySelector('.price output')),
    // Each transaction as its name, what it sent while running and what its commit sent.
    transactions: () =>
      [...host.querySelectorAll('.transactions > li')].map((tx) => [
        clean(tx.querySelector('.name code')),
        verbs(tx, '.during code'),
        verbs(tx, '.flushed code'),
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

const own = 'TransactionalDiscount.salePrice';
const readOnly = 'ReadOnlyDiscount.salePrice';
const repository = 'SimpleJpaRepository.findById';
const visits = 'Visits.count';
const select = ['select'];
const insert = ['insert'];

// What the recording holds for each setup, written out.
const setups = [
  {
    method: 'transactional',
    view: 'on',
    price: 8,
    transactions: [
      [own, select, ['update']],
      [visits, insert, []],
    ],
    why: 'Nobody had to call save()',
  },
  {
    method: 'transactional',
    view: 'off',
    price: 8,
    transactions: [
      [own, select, ['update']],
      [visits, insert, []],
    ],
    why: 'Nobody had to call save()',
  },
  {
    method: 'readOnly',
    view: 'on',
    price: 8,
    transactions: [
      [readOnly, select, []],
      [visits, insert, ['update']],
    ],
    why: 'did not forget the change',
  },
  {
    method: 'readOnly',
    view: 'off',
    price: 10,
    transactions: [
      [readOnly, select, []],
      [visits, insert, []],
    ],
    why: 'loads its entities read-only',
  },
  {
    method: 'plain',
    view: 'on',
    price: 8,
    transactions: [
      [repository, select, []],
      [visits, insert, ['update']],
    ],
    why: 'nothing to do with prices',
  },
  {
    method: 'plain',
    view: 'off',
    price: 10,
    transactions: [
      [repository, select, []],
      [visits, insert, []],
    ],
    why: 'Nothing was watching',
  },
] as const;

describe('Saved without save', () => {
  afterEach(() => localStorage.clear());

  it('starts read-only with open-in-view on and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.method()).toBe('readOnly');
    expect(lesson.view()).toBe('on');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.price()).toBe('?');
    expect(lesson.transactions()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it.each(setups)('replays $method with open-in-view $view', async (recorded) => {
    const lesson = await render();
    await lesson.choose('method', recorded.method);
    await lesson.choose('view', recorded.view);
    await lesson.predict(recorded.price);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.price}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.price()).toBe(String(recorded.price));
    expect(lesson.transactions()).toEqual(recorded.transactions);
    expect(lesson.code()).toEqual([
      recording[recorded.method],
      recording.controller,
      recording.visits,
    ]);
    expect(lesson.marked()).toEqual(['product.setPrice(product.getPrice() - 2);', 'visits.count(']);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict(10);
    await lesson.run();

    expect(lesson.verdict()).toBe('You said 10. It was 8.');
  });

  it.each([
    ['method', 'plain'],
    ['view', 'off'],
  ])('asks for a new prediction when %s changes', async (name, value) => {
    const lesson = await render();
    await lesson.predict(8);
    await lesson.run();

    await lesson.choose(name, value);

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.price()).toBe('?');
    expect(lesson.transactions()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: answer the same without changing the row');
    expect(lesson.doneWhen()).toContain('the table still says 10');
    expect(lesson.solutionCode()).toEqual([
      recording.untouched,
      recording.controller,
      recording.visits,
      recording.product,
      recording.repository,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(10);
    expect(progress.isDone('saved-without-save')).toBe(false);

    await lesson.run();

    expect(progress.isDone('saved-without-save')).toBe(true);
  });
});
