import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { SignInWithASession } from './sign-in-with-a-session';

async function render() {
  const fixture = TestBed.createComponent(SignInWithASession);
  fixture.componentRef.setInput('slug', 'sign-in-with-a-session');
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
    cookie: () => clean(host.querySelector('.browser code')),
    memory: () => clean(host.querySelector('.memory p')),
    steps: () => [...host.querySelectorAll('.steps li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const name = 'Her name';
const page = 'The sign-in page';

const signedIn = [
  'GET /me, no cookie → 302 to /login',
  'POST /login, name and password → 302 to /me?continue, with a cookie',
  'GET /me, the cookie → 200 ana',
];
const held = 'One session: the id in the cookie → ana';
const empty = 'No sessions';

const variants = [
  {
    variant: 'nothing',
    guess: name,
    memory: held,
    last: ['GET /me, the same cookie → 200 ana'],
    says: 'travelled once',
  },
  {
    variant: 'signOut',
    guess: page,
    memory: empty,
    last: ['Ana signs out', 'GET /me, the same cookie → 302 to /login'],
    says: 'opens nothing',
  },
  {
    variant: 'restart',
    guess: page,
    memory: empty,
    last: ['The application is restarted', 'GET /me, the same cookie → 302 to /login'],
    says: 'never seen this id',
  },
] as const;

describe('Sign in with a session', () => {
  afterEach(() => localStorage.clear());

  it('shows Ana signed in, and asks what comes later', async () => {
    const lesson = await render();

    expect(lesson.steps()).toEqual([...signedIn, 'GET /me, the same cookie → ?']);
    expect(lesson.cookie()).toBe(recording.cookie);
    expect(lesson.memory()).toBe(held);
    expect(lesson.code()).toBe(recording.rules);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the last request: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);

    await lesson.predict(recorded.guess);
    await lesson.run();

    expect(lesson.steps()).toEqual([...signedIn, ...recorded.last]);
    expect(lesson.cookie()).toBe(recording.cookie);
    expect(lesson.memory()).toBe(recorded.memory);
    expect(lesson.verdict()).toBe(`Right: she gets ${recorded.guess.toLowerCase()}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for something else', async () => {
    const lesson = await render();
    await lesson.choose('restart');
    await lesson.predict(name);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “Her name”. She gets the sign-in page.');

    await lesson.choose('nothing');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.memory()).toBe(held);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.rules, recording.visits]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(name);
    expect(TestBed.inject(Progress).isDone('sign-in-with-a-session')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('sign-in-with-a-session')).toBe(true);
  });
});
