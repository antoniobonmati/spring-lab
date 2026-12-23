import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { OneRowOneObject } from './one-row-one-object';

async function render() {
  const fixture = TestBed.createComponent(OneRowOneObject);
  fixture.componentRef.setInput('slug', 'one-row-one-object');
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
    predict: (price: number) => click(`input[name="prediction"][value="${price}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    row: () => clean(host.querySelector('.table b')),
    object: () => clean(host.querySelector('.object output')),
    names: () => all('.object li'),
    sent: () => all('.sent code'),
    sentNothing: () => clean(host.querySelector('.sent .nothing')),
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

const where = (column: string) =>
  `select p1_0.id,p1_0.name,p1_0.price from product p1_0 where p1_0.${column}=?`;

// What the recording holds for each way, written out.
const ways = [
  {
    way: 'BY_ID',
    price: 10,
    wrong: 12,
    sent: [],
    why: 'No SQL at all',
    marks: ['case BY_ID -> products.findById(id).orElseThrow();'],
  },
  {
    way: 'BY_QUERY',
    price: 10,
    wrong: 12,
    sent: [where('id')],
    why: 'kept the object it had',
    marks: [
      'case BY_QUERY -> products.queryById(id);',
      '@Query("select p from Product p where p.id = :id")',
    ],
  },
  {
    way: 'BY_PRICE',
    price: 10,
    wrong: 12,
    sent: [where('price')],
    why: 'does not match your own query',
    marks: [
      'case BY_PRICE -> products.findByPrice(12).getFirst();',
      'List<Product> findByPrice(int price);',
    ],
  },
  {
    way: 'REFRESH',
    price: 12,
    wrong: 10,
    sent: [where('id')],
    why: 'write the row over the object',
    marks: ['entities.refresh(first);'],
  },
] as const;

describe('One row, one object', () => {
  afterEach(() => localStorage.clear());

  it('starts on findById and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('BY_ID');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.object()).toBe('?');
    expect(lesson.row()).toBe('?');
    expect(lesson.sent()).toEqual([]);
    expect(lesson.sentNothing()).toBe('');
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays the second read $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.price);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.price}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.row()).toBe('12');
    expect(lesson.object()).toBe(String(recorded.price));
    expect(lesson.names()).toEqual(['first', 'again']);
    expect(lesson.sent()).toEqual(recorded.sent);
    expect(lesson.sentNothing()).toBe(
      recorded.sent.length ? '' : 'Nothing: the answer came from memory.',
    );
    expect(lesson.code()).toEqual([recording.prices, recording.repository]);
    expect(lesson.marked()).toEqual(recorded.marks);
  });

  it.each(ways)('corrects a wrong prediction for $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.price}.`);
  });

  it('asks for a new prediction when the way changes', async () => {
    const lesson = await render();
    await lesson.predict(10);
    await lesson.run();

    await lesson.choose('REFRESH');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.object()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: get the new price');
    expect(lesson.doneWhen()).toContain('first 10, again 12');
    expect(lesson.solutionCode()).toEqual([
      recording.product,
      recording.repository,
      recording.raiser,
      recording.check,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(10);
    expect(progress.isDone('one-row-one-object')).toBe(false);

    await lesson.run();

    expect(progress.isDone('one-row-one-object')).toBe(true);
  });
});
