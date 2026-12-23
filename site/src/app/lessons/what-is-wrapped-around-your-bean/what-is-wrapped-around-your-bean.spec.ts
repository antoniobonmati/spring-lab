import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhatIsWrappedAroundYourBean } from './what-is-wrapped-around-your-bean';

async function render() {
  const fixture = TestBed.createComponent(WhatIsWrappedAroundYourBean);
  fixture.componentRef.setInput('slug', 'what-is-wrapped-around-your-bean');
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
    outside: () => host.querySelector<HTMLInputElement>('input[name="outside"]:checked')?.value,
    choose: (outside: string) => click(`input[name="outside"][value="${outside}"]`),
    predict: (begun: number) => click(`input[name="prediction"][value="${begun}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    bean: () => clean(host.querySelector('.bean code')),
    // For each call, its layers from the outside in, with what each did.
    calls: () =>
      [...host.querySelectorAll('.call')].map((call) =>
        [...call.querySelectorAll('.layer')].map(
          (layer) => `${clean(layer.querySelector('b'))}: ${clean(layer.querySelector('span'))}`,
        ),
      ),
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

const aspect = 'your aspect: logs before and after';

// What the recording holds for each order, written out.
const orders = [
  {
    outside: 'cache',
    begun: 1,
    wrong: 2,
    calls: [
      [
        aspect,
        'the cache: finds nothing, asks inside',
        'the transaction: begins and commits',
        'your method: runs',
      ],
      [
        aspect,
        'the cache: finds it and answers',
        'the transaction: not reached',
        'your method: not reached',
      ],
    ],
    why: 'No transaction, no connection',
  },
  {
    outside: 'transaction',
    begun: 2,
    wrong: 1,
    calls: [
      [
        aspect,
        'the transaction: begins and commits',
        'the cache: finds nothing, asks inside',
        'your method: runs',
      ],
      [
        aspect,
        'the transaction: begins and commits',
        'the cache: finds it and answers',
        'your method: not reached',
      ],
    ],
    why: 'takes a connection from the pool',
  },
] as const;

describe('What is wrapped around your bean?', () => {
  afterEach(() => localStorage.clear());

  it('starts with the transaction outside and shows no layer before the run', async () => {
    const lesson = await render();

    expect(lesson.outside()).toBe('transaction');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.bean()).toBe('?');
    expect(lesson.calls()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it.each(orders)('replays both calls with the $outside outside', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.outside);
    await lesson.predict(recorded.begun);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.begun}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.bean()).toBe('PriceService$$SpringCGLIB');
    expect(lesson.calls()).toEqual(recorded.calls);
    expect(lesson.code().slice(0, 3)).toEqual([
      recording.service,
      recording[recorded.outside],
      recording.aspect,
    ]);
    for (const line of recording.runs[recorded.outside].calls.flat()) {
      expect(lesson.code()[3]).toContain(line);
    }
    expect(lesson.marked()).toEqual(['order = 10', '@Order(1)']);
  });

  it.each(orders)('corrects a wrong prediction for the $outside outside', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.outside);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.begun}.`);
  });

  it('asks for a new prediction when the order changes', async () => {
    const lesson = await render();
    await lesson.predict(2);
    await lesson.run();

    await lesson.choose('cache');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.calls()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: make the cache hit cost no transaction');
    expect(lesson.doneWhen()).toContain('one line creating a new transaction');
    expect(lesson.solutionCode()).toEqual([
      recording.app,
      recording.cache,
      recording.service,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('what-is-wrapped-around-your-bean')).toBe(false);

    await lesson.run();

    expect(progress.isDone('what-is-wrapped-around-your-bean')).toBe(true);
  });
});
