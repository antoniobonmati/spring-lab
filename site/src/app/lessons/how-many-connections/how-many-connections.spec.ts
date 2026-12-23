import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { HowManyConnections } from './how-many-connections';

async function render() {
  const fixture = TestBed.createComponent(HowManyConnections);
  fixture.componentRef.setInput('slug', 'how-many-connections');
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
    shop: () => host.querySelector<HTMLInputElement>('input[name="shop"]:checked')?.value,
    choose: (shop: string) => click(`input[name="shop"][value="${shop}"]`),
    predict: (free: number) => click(`input[name="prediction"][value="${free}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    pool: () => all('.pool li'),
    requests: () => all('.requests li'),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const quoting = [
  'GET /quotes/coffee waiting for the courier',
  'GET /quotes/tea waiting for the courier',
];

// What the recording holds for each shop, written out.
const ways = [
  {
    shop: 'openInView',
    free: 0,
    wrong: 2,
    pool: ['held by /quotes/coffee', 'held by /quotes/tea'],
    stock: 'GET /stock/coffee waiting for a connection',
    why: 'keep the connection as long as the context lives',
    service: 'readThenAsk',
    properties: 'properties',
  },
  {
    shop: 'closed',
    free: 2,
    wrong: 0,
    pool: ['free', 'free'],
    stock: 'GET /stock/coffee answered before the courier',
    why: 'went back to the pool before the courier was called',
    service: 'readThenAsk',
    properties: 'offProperties',
  },
  {
    shop: 'inside',
    free: 0,
    wrong: 1,
    pool: ['held by /quotes/coffee', 'held by /quotes/tea'],
    stock: 'GET /stock/coffee waiting for a connection',
    why: 'the transaction itself is still running',
    service: 'askInTransaction',
    properties: 'offProperties',
  },
] as const;

describe('How many connections?', () => {
  afterEach(() => localStorage.clear());

  it('starts on the default and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.shop()).toBe('openInView');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.pool()).toEqual(['?', '?']);
    expect(lesson.requests()).toEqual([
      'GET /quotes/coffee ?',
      'GET /quotes/tea ?',
      'GET /stock/coffee ?',
    ]);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays the shop $shop', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.shop);
    await lesson.predict(recorded.free);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.free}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.pool()).toEqual(recorded.pool);
    expect(lesson.requests()).toEqual([...quoting, recorded.stock]);
    expect(lesson.code()).toEqual([
      recording[recorded.service],
      recording.catalog,
      recording[recorded.properties],
    ]);
  });

  it.each(ways)('corrects a wrong prediction for $shop', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.shop);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.free}.`);
  });

  it('asks for a new prediction when the shop changes', async () => {
    const lesson = await render();
    await lesson.predict(2);
    await lesson.run();

    await lesson.choose('closed');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.pool()).toEqual(['?', '?']);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('spring.datasource.hikari.maximum-pool-size=1');
    expect(lesson.doneWhen()).toContain('answers at once');
    expect(lesson.solutionCode()).toEqual([
      recording.buildProperties,
      recording.product,
      recording.repository,
      recording.catalog,
      recording.courier,
      recording.quotes,
      recording.readThenAsk,
      recording.controller,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(2);
    expect(progress.isDone('how-many-connections')).toBe(false);

    await lesson.run();

    expect(progress.isDone('how-many-connections')).toBe(true);
  });
});
