import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { LetTheDatabaseSayNo } from './let-the-database-say-no';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(LetTheDatabaseSayNo);
  fixture.componentRef.setInput('slug', 'let-the-database-say-no');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const run = () => host.querySelector<HTMLButtonElement>('.run');
  return {
    choose: (variant: string) => click(`input[name="variant"][value="${variant}"]`),
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => run()?.disabled,
    code: () => host.querySelector('[setup] code')?.textContent,
    steps: () =>
      [...host.querySelectorAll<HTMLTableRowElement>('.race tbody tr')].map((row) =>
        [...row.cells].map(clean).join(' | '),
      ),
    accounts: () => [...host.querySelectorAll('.accounts li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const email = 'ana@example.com';
const asks = 'Asks: is it taken? | no | no';

const variants = [
  {
    variant: 'check',
    code: recording.checkThenSave,
    steps: [asks, 'Saves | saved | saved', 'Answers | 201 Created | 201 Created'],
    accounts: [email, email],
    answer: 'out of date a moment later',
  },
  {
    variant: 'transaction',
    code: recording.inOneTransaction,
    steps: [asks, 'Saves | saved | saved', 'Answers | 201 Created | 201 Created'],
    accounts: [email, email],
    answer: 'does not stop another request',
  },
  {
    variant: 'unique',
    code: recording.v2.sql,
    steps: [asks, 'Saves | saved | refused', 'Answers | 201 Created | 500 Internal Server Error'],
    accounts: [email],
    answer: 'as if your server had broken',
  },
  {
    variant: 'handled',
    code: recording.takenEmail,
    steps: [asks, 'Saves | saved | refused', 'Answers | 201 Created | 409 Conflict'],
    accounts: [email],
    answer: 'the handler turns its refusal into 409',
  },
] as const;

const unknown = ['Asks: is it taken? | ? | ?', 'Saves | ? | ?', 'Answers | ? | ?'];

describe('Let the database say no', () => {
  afterEach(() => localStorage.clear());

  it('asks for a prediction before anything happens', async () => {
    const lesson = await render();

    expect(lesson.steps()).toEqual(unknown);
    expect(lesson.accounts()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the two sign-ups: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict(1);
    await lesson.run();

    expect(lesson.steps()).toEqual(recorded.steps);
    expect(lesson.accounts()).toEqual(recorded.accounts);
    expect(lesson.answer()).toContain(recorded.answer);
  });

  it('says whether the prediction was right, and asks again for another version', async () => {
    const lesson = await render();

    await lesson.predict(1);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 1. The database has 2 accounts.');

    await lesson.choose('unique');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual(unknown);
    expect(lesson.answer()).toBe('');

    await lesson.predict(1);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: 1 account.');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.booking.sql, recording.bookingController]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(2);
    expect(TestBed.inject(Progress).isDone('let-the-database-say-no')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('let-the-database-say-no')).toBe(true);
  });
});
