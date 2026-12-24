import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { SignInWithSomebodyElse } from './sign-in-with-somebody-else';

async function render() {
  const fixture = TestBed.createComponent(SignInWithSomebodyElse);
  fixture.componentRef.setInput('slug', 'sign-in-with-somebody-else');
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
    signingOut: () =>
      host.querySelector<HTMLInputElement>('input[name="signingOut"]:checked')?.value,
    choose: (value: string) => click(`input[name="signingOut"][value="${value}"]`),
    predict: (outcome: string) => click(`input[name="prediction"][value="${outcome}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    hops: (phase: string) => all(`.phase[data-phase="${phase}"] li`),
    remembers: () => all('.remembers li'),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const ASKED = 'Yes, she is asked';
const NOT_ASKED = 'No, she walks in';

describe('Sign in with somebody else', () => {
  afterEach(() => localStorage.clear());

  it('shows how she signs in, and nothing of what comes after', async () => {
    const lesson = await render();

    expect(lesson.signingOut()).toBe('default');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.hops('signIn')).toHaveLength(recording.runs.default.signIn.length);
    expect(lesson.hops('signIn')[4]).toBe(
      'browser → sign-in server POST /login Her password goes here, and only here',
    );
    expect(lesson.hops('signIn')[7]).toBe('shop → sign-in server POST /oauth2/token');
    expect(lesson.hops('signOut')).toEqual([]);
    expect(lesson.hops('again')).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('lets her back in without a password when only the shop forgot her', async () => {
    const lesson = await render();
    await lesson.predict(ASKED);
    await lesson.run();

    expect(lesson.verdict()).toBe('You said yes, she is asked. No, she walks in.');
    expect(lesson.hops('again')).toHaveLength(recording.runs.default.again.length);
    expect(lesson.hops('again').join(' ')).not.toContain('password');
    expect(lesson.remembers()).toEqual([
      'The shop: forgot her',
      'The sign-in server: still knows her',
    ]);
  });

  it('asks again when signing out reaches the sign-in server', async () => {
    const lesson = await render();
    await lesson.choose('everywhere');
    await lesson.predict(ASKED);
    await lesson.run();

    expect(lesson.verdict()).toBe('Right: yes, she is asked.');
    expect(lesson.hops('signOut').join(' ')).toContain('sign-in server GET /connect/logout');
    expect(lesson.hops('again').join(' ')).toContain('Her password goes here');
    expect(lesson.remembers()).toEqual(['The shop: forgot her', 'The sign-in server: forgot her']);
  });

  it('asks again when the way of signing out changes', async () => {
    const lesson = await render();
    await lesson.predict(ASKED);
    await lesson.run();
    await lesson.choose('everywhere');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.hops('signOut')).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is what ran', async () => {
    const lesson = await render();

    expect(lesson.doneWhen()).toContain('asked for the password');
    expect(lesson.solutionCode()).toEqual([
      recording.serverDependency,
      recording.server,
      recording.clientDependency,
      recording.shop,
      recording.account,
      recording.everywhere,
      recording.needsSecret,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(NOT_ASKED);
    expect(progress.isDone('sign-in-with-somebody-else')).toBe(false);

    await lesson.run();

    expect(progress.isDone('sign-in-with-somebody-else')).toBe(true);
  });
});
