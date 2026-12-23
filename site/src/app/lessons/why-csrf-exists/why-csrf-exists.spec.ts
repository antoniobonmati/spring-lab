import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhyCsrfExists } from './why-csrf-exists';

async function render() {
  const fixture = TestBed.createComponent(WhyCsrfExists);
  fixture.componentRef.setInput('slug', 'why-csrf-exists');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const checked = (name: string) =>
    host.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value;
  return {
    settings: () => [checked('knows'), checked('protection')],
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (outcome: string) => click(`input[name="prediction"][value="${outcome}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    bankCode: () => host.querySelector('[setup] app-code-sample code')?.textContent,
    forged: () => clean(host.querySelector('.forged code')),
    added: () => clean(host.querySelector('.added b')),
    status: () => clean(host.querySelector('.reply b')),
    money: () => clean(host.querySelector('.money b')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
  };
}

const GOES = 'The money goes';
const REFUSED = 'It is refused';

const runs = [
  ['basic', 'off', GOES, 'Authorization: Basic', '200', '100 € → 50 €', 'sets no cookie'],
  ['basic', 'on', REFUSED, 'Authorization: Basic', '403', '100 € → 100 €', 'no CSRF token'],
  ['cookie', 'off', GOES, 'Cookie', '200', '100 € → 50 €', 'cookie of her session'],
  ['cookie', 'on', REFUSED, 'Cookie', '403', '100 € → 100 €', 'cannot read'],
  ['token', 'off', REFUSED, 'nothing', '401', '100 € → 100 €', 'never adds one'],
  ['token', 'on', REFUSED, 'nothing', '403', '100 € → 100 €', 'not 401'],
] as const;

describe('Why CSRF exists', () => {
  afterEach(() => localStorage.clear());

  it('starts with the unprotected bank that has no cookie, and shows nothing of the answer', async () => {
    const lesson = await render();

    expect(lesson.settings()).toEqual(['basic', 'off']);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.bankCode()).toBe(recording.basic);
    expect(lesson.forged()).toBe('POST /transfer Origin: http://evil.example amount=50&to=mallory');
    expect([lesson.added(), lesson.status(), lesson.money()]).toEqual(['?', '?', '100 € → ?']);
    expect(lesson.result()).toBe('');
  });

  it.each(runs)(
    'replays the forged transfer: %s, protection %s',
    async (knows, protection, outcome, added, status, money, says) => {
      const lesson = await render();
      await lesson.choose('knows', knows);
      await lesson.choose('protection', protection);
      await lesson.predict(outcome);
      await lesson.run();

      expect(lesson.bankCode()).toBe(recording[knows]);
      expect(lesson.added()).toBe(added);
      expect(lesson.status().split(' ')[0]).toBe(status);
      expect(lesson.money()).toBe(money);
      expect(lesson.verdict()).toBe(`Right: ${outcome.toLowerCase()}.`);
      expect(lesson.result()).toContain(says);
    },
  );

  it('corrects a wrong prediction, and asks again when a setting changes', async () => {
    const lesson = await render();
    await lesson.predict(REFUSED);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said it is refused. The money goes.');

    await lesson.choose('protection', 'on');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.money()).toBe('100 € → ?');
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is what ran', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.transferPage]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(GOES);
    expect(progress.isDone('why-csrf-exists')).toBe(false);

    await lesson.run();

    expect(progress.isDone('why-csrf-exists')).toBe(true);
  });
});
