import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhatAProxyCannotTouch } from './what-a-proxy-cannot-touch';

async function render() {
  const fixture = TestBed.createComponent(WhatAProxyCannotTouch);
  fixture.componentRef.setInput('slug', 'what-a-proxy-cannot-touch');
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
    method: () => host.querySelector<HTMLInputElement>('input[name="method"]:checked')?.value,
    choose: (method: string) => click(`input[name="method"][value="${method}"]`),
    predict: (answer: string) => click(`input[name="prediction"][value="${answer}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    // The fields of the proxy, then of your object.
    fields: () => all('.object dd'),
    ranIn: () => all('.object.ran .type'),
    transaction: () => clean(host.querySelector('.transaction')),
    got: () => clean(host.querySelector('.got')),
    failure: () => clean(host.querySelector('.failure')),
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

const npe = 'a NullPointerException';
const proxy = 'PriceList$$SpringCGLIB';

// What the recording holds for each method, written out.
const methods = [
  {
    method: 'currency',
    answer: 'EUR',
    wrong: 'null',
    ranIn: 'PriceList',
    transaction: 'begun',
    why: 'calls the same method on your object',
  },
  {
    method: 'finalCurrency',
    answer: 'null',
    wrong: 'EUR',
    ranIn: proxy,
    transaction: 'none',
    why: 'with no error and no transaction',
  },
  {
    method: 'finalPrice',
    answer: npe,
    wrong: '3 EUR',
    ranIn: proxy,
    transaction: 'none',
    why: 'the cause is one word: final',
  },
] as const;

describe('What a proxy cannot touch', () => {
  afterEach(() => localStorage.clear());

  it('starts on the final method and shows nothing of the run', async () => {
    const lesson = await render();

    expect(lesson.method()).toBe('finalCurrency');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.fields()).toEqual(['?', '?', '?', '?']);
    expect(lesson.ranIn()).toEqual([]);
    expect([lesson.transaction(), lesson.got()]).toEqual(['?', '?']);
    expect(lesson.result()).toBe('');
  });

  it.each(methods)('replays the call of $method', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.method);
    await lesson.predict(recorded.answer);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.answer}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.fields()).toEqual(['null', 'null', 'EUR', 'Rates']);
    expect(lesson.ranIn()).toEqual([recorded.ranIn]);
    expect(lesson.transaction()).toBe(recorded.transaction);
    expect(lesson.got()).toBe(recorded.answer);
    expect(lesson.failure()).toBe(recording.runs[recorded.method].error ?? '');
    expect(lesson.code()).toEqual([recording.priceList]);
    expect(lesson.marked()).toEqual([`${recorded.method}()`]);
  });

  it.each(methods)('corrects a wrong prediction for $method', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.method);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(
      `You said ${recorded.wrong}. The caller gets ${recorded.answer}.`,
    );
  });

  it('asks for a new prediction when the method changes', async () => {
    const lesson = await render();
    await lesson.predict('null');
    await lesson.run();

    await lesson.choose('currency');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.ranIn()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: remove final');
    expect(lesson.doneWhen()).toContain('currency: null');
    expect(lesson.doneWhen()).toContain('currency: EUR');
    expect(lesson.solutionCode()).toEqual([recording.fixed, recording.runner]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('EUR');
    expect(progress.isDone('what-a-proxy-cannot-touch')).toBe(false);

    await lesson.run();

    expect(progress.isDone('what-a-proxy-cannot-touch')).toBe(true);
  });
});
