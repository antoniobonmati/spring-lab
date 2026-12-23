import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { AllOfItOrNoneOfIt } from './all-of-it-or-none-of-it';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(AllOfItOrNoneOfIt);
  fixture.componentRef.setInput('slug', 'all-of-it-or-none-of-it');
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
    code: () => host.querySelector('[setup] code')?.textContent,
    balances: () => [...host.querySelectorAll('.accounts > div')].map(clean),
    total: () => clean(host.querySelector('.total')),
    events: () => [...host.querySelectorAll('.events li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const variants = [
  {
    variant: 'none',
    code: recording.noTransaction,
    ana: 70,
    total: 120,
    events: ['No transaction of yours', 'The client gets 500'],
    says: 'saved on its own',
  },
  {
    variant: 'one',
    code: recording.oneTransaction,
    ana: 100,
    total: 150,
    events: ['begin OneTransaction.send', 'rollback OneTransaction.send', 'The client gets 500'],
    says: 'rolled back',
  },
  {
    variant: 'caught',
    code: recording.catchesInside,
    ana: 70,
    total: 120,
    events: ['begin CatchesInside.send', 'commit CatchesInside.send', 'The client gets 200'],
    says: 'only sees what leaves the method',
  },
] as const;

describe('All of it, or none of it', () => {
  afterEach(() => localStorage.clear());

  it('shows both accounts before the transfer, and asks for a prediction', async () => {
    const lesson = await render();

    expect(lesson.balances()).toEqual(['Ana 100', 'Ben, closed 50']);
    expect(lesson.total()).toBe('In both accounts: 150');
    expect(lesson.events()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the failed transfer: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict(100);
    await lesson.run();

    expect(lesson.balances()).toEqual([`Ana ${recorded.ana}`, 'Ben, closed 50']);
    expect(lesson.total()).toBe(`In both accounts: ${recorded.total}`);
    expect(lesson.events()).toEqual(recorded.events);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('says whether the prediction was right, and asks again for another method', async () => {
    const lesson = await render();

    await lesson.predict(100);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 100. Ana has 70.');

    await lesson.choose('one');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.total()).toBe('In both accounts: 150');
    await lesson.predict(100);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: Ana has 100.');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.migration,
      recording.lending,
      recording.loans,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(70);
    expect(TestBed.inject(Progress).isDone('all-of-it-or-none-of-it')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('all-of-it-or-none-of-it')).toBe(true);
  });
});
