import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhatRollsBack } from './what-rolls-back';

async function render() {
  const fixture = TestBed.createComponent(WhatRollsBack);
  fixture.componentRef.setInput('slug', 'what-rolls-back');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (variant: string) => click(`input[name="variant"][value="${variant}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () => host.querySelector('[setup] code')?.textContent,
    family: () => [...host.querySelectorAll('.family li')].map(clean),
    thrown: () => clean(host.querySelector('.family .thrown b')),
    orders: () => [...host.querySelectorAll('.orders li')].map(clean),
    outcome: () => clean(host.querySelector('.outcome')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const variants = [
  {
    variant: 'unchecked',
    code: recording.throwsUnchecked,
    thrown: 'IllegalStateException',
    orders: [],
    outcome: 'Rolled back. The client gets 500.',
    says: 'unchecked',
  },
  {
    variant: 'checked',
    code: recording.throwsChecked,
    thrown: 'OutOfStockException',
    orders: ['Mug'],
    outcome: 'Committed. The client gets 500.',
    says: 'does not roll back',
  },
  {
    variant: 'rollbackFor',
    code: recording.rollsBackForChecked,
    thrown: 'OutOfStockException',
    orders: [],
    outcome: 'Rolled back. The client gets 500.',
    says: 'rollbackFor',
  },
] as const;

describe('What rolls back?', () => {
  afterEach(() => localStorage.clear());

  it('shows what is thrown, but not what happens to it', async () => {
    const lesson = await render();

    expect(lesson.family()).toEqual([
      'Throwable',
      'Error',
      'Exception',
      'RuntimeException',
      'IllegalStateException thrown',
    ]);
    expect(lesson.orders()).toEqual([]);
    expect(lesson.outcome()).toBe('Not run yet.');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays what stayed: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict('Not saved');
    await lesson.run();

    expect(lesson.thrown()).toBe(recorded.thrown);
    expect(lesson.orders()).toEqual(recorded.orders);
    expect(lesson.outcome()).toBe(recorded.outcome);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('writes the default rules on the family after the run', async () => {
    const lesson = await render();
    await lesson.choose('checked');
    await lesson.predict('Saved');
    await lesson.run();

    expect(lesson.family()).toEqual([
      'Throwable',
      'Error rolls back',
      'Exception commits',
      'RuntimeException rolls back',
      'OutOfStockException thrown',
    ]);
  });

  it('says whether the prediction was right, and asks again for another method', async () => {
    const lesson = await render();

    await lesson.predict('Saved');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “Saved”. The order is not saved.');

    await lesson.choose('checked');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.outcome()).toBe('Not run yet.');
    await lesson.predict('Saved');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: the order is saved.');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.migration,
      recording.stockException,
      recording.orderService,
      recording.orderController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('Saved');
    expect(TestBed.inject(Progress).isDone('what-rolls-back')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('what-rolls-back')).toBe(true);
  });
});
