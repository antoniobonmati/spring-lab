import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { TryAgainCarefully } from './try-again-carefully';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(TryAgainCarefully);
  fixture.componentRef.setInput('slug', 'try-again-carefully');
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
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () =>
      [...host.querySelectorAll('[setup] app-code-sample code')].map((code) => code.textContent),
    statement: () => [...host.querySelectorAll('.statement li')].map(clean),
    total: () => clean(host.querySelector('.total')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const lost = '503, answer lost';
const arrived = '200, answer arrives';

const variants = [
  {
    variant: 'noKey',
    charges: 3,
    total: 'Taken from the card: 75 €',
    statement: [
      `Try 1 no key 25 € taken ${lost}`,
      `Try 2 no key 25 € taken ${lost}`,
      `Try 3 no key 25 € taken ${arrived}`,
    ],
    says: 'had already moved',
  },
  {
    variant: 'freshKey',
    charges: 3,
    total: 'Taken from the card: 75 €',
    statement: [
      `Try 1 random key 1 25 € taken ${lost}`,
      `Try 2 random key 2 25 € taken ${lost}`,
      `Try 3 random key 3 25 € taken ${arrived}`,
    ],
    says: 'runs again on every try',
  },
  {
    variant: 'orderKey',
    charges: 1,
    total: 'Taken from the card: 25 €',
    statement: [
      `Try 1 order-7 25 € taken ${lost}`,
      `Try 2 order-7 nothing taken ${lost}`,
      `Try 3 order-7 nothing taken ${arrived}`,
    ],
    says: 'the same on every try',
  },
] as const;

describe('Try again, carefully', () => {
  afterEach(() => localStorage.clear());

  it('shows an untouched card and asks how often it is charged', async () => {
    const lesson = await render();

    expect(lesson.statement()).toEqual([]);
    expect(lesson.total()).toBe('Taken from the card: 0 €');
    expect(lesson.code()).toEqual([recording.noKey]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays every try: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual([recording[recorded.variant]]);

    await lesson.predict(recorded.charges);
    await lesson.run();

    expect(lesson.statement()).toEqual(recorded.statement);
    expect(lesson.total()).toBe(recorded.total);
    expect(lesson.verdict()).toContain('Right: ');
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another shop', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 1. The card is charged 3 times.');

    await lesson.choose('orderKey');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
    await lesson.predict(1);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: the card is charged once.');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.properties,
      recording.buildApp,
      recording.bookOrders,
      recording.supplierClient,
      recording.supplier,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(1);
    expect(TestBed.inject(Progress).isDone('try-again-carefully')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('try-again-carefully')).toBe(true);
  });
});
