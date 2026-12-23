import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { PasswordsYouCannotReadBack } from './passwords-you-cannot-read-back';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(PasswordsYouCannotReadBack);
  fixture.componentRef.setInput('slug', 'passwords-you-cannot-read-back');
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
    rows: () => [...host.querySelectorAll('.rows li')].map((row) => clean(row)),
    signIns: () => [...host.querySelectorAll('.sign-ins li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const same = 'The same value';
const different = 'Two different values';

const variants = [
  {
    variant: 'asTyped',
    code: recording.asTyped,
    guess: same,
    values: ['value 1', 'value 1'],
    says: 'reads both passwords',
  },
  {
    variant: 'sha256',
    code: recording.sha256,
    guess: same,
    values: ['value 1', 'value 1'],
    says: 'give away equal passwords',
  },
  {
    variant: 'bcrypt',
    code: recording.bcrypt,
    guess: different,
    values: ['value 1', 'value 2'],
    says: 'random salt',
  },
] as const;

describe('Passwords you cannot read back', () => {
  afterEach(() => localStorage.clear());

  it('shows the two accounts before anything is kept', async () => {
    const lesson = await render();

    expect(lesson.rows()).toEqual(['ana ?', 'ben ?']);
    expect(lesson.signIns()).toEqual([]);
    expect(lesson.code()).toBe(recording.asTyped);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays what is kept: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict(recorded.guess);
    await lesson.run();

    const { shape } = recording.runs[recorded.variant];
    expect(lesson.rows()).toEqual([
      `ana ${shape} ${recorded.values[0]}`,
      `ben ${shape} ${recorded.values[1]}`,
    ]);
    expect(lesson.signIns()).toEqual(['Ana, right password: 200', 'Ana, wrong password: 401']);
    expect(lesson.verdict()).toBe(`Right: ${recorded.guess.toLowerCase()}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another way', async () => {
    const lesson = await render();
    await lesson.predict(different);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “Two different values”. The same value.');

    await lesson.choose('bcrypt');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.rows()).toEqual(['ana ?', 'ben ?']);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.signIn, recording.meController]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(same);
    expect(TestBed.inject(Progress).isDone('passwords-you-cannot-read-back')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('passwords-you-cannot-read-back')).toBe(true);
  });
});
