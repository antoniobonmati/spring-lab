import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhatATokenProves } from './what-a-token-proves';

async function render() {
  const fixture = TestBed.createComponent(WhatATokenProves);
  fixture.componentRef.setInput('slug', 'what-a-token-proves');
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
    checked: (name: string) =>
      host.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value,
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (outcome: string) => click(`input[name="prediction"][value="${outcome}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    token: () => all('.token li'),
    answer: () => clean(host.querySelector('.stamp')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    setup: () => clean(host.querySelector('[setup] app-code-sample')),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const tokens = [
  { token: 'asIssued', keysOnly: 'Accepted', checked: 'Accepted' },
  { token: 'changed', keysOnly: 'Refused', checked: 'Refused' },
  { token: 'otherKey', keysOnly: 'Refused', checked: 'Refused' },
  { token: 'expiredJustNow', keysOnly: 'Accepted', checked: 'Accepted' },
  { token: 'expired', keysOnly: 'Refused', checked: 'Refused' },
  { token: 'noExpiry', keysOnly: 'Accepted', checked: 'Accepted' },
  { token: 'otherAudience', keysOnly: 'Accepted', checked: 'Refused' },
] as const;

const cases = tokens.flatMap(({ token, keysOnly, checked }) => [
  { token, config: 'keysOnly' as const, outcome: keysOnly },
  { token, config: 'checked' as const, outcome: checked },
]);

describe('What a token proves', () => {
  afterEach(() => localStorage.clear());

  it('shows the claims of the token that arrives, and no answer yet', async () => {
    const lesson = await render();

    expect(lesson.checked('token')).toBe('expiredJustNow');
    expect(lesson.checked('config')).toBe('keysOnly');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.token()).toEqual([
      'sub "ana"',
      'iss "https://sign-in.example"',
      'aud "shop-api"',
      'scope "orders.read"',
      'exp 30 seconds ago',
      'signed with the sign-in server’s key',
      'signature left out',
    ]);
    expect(lesson.answer()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it.each(cases)('replays $token with $config', async ({ token, config, outcome }) => {
    const lesson = await render();
    await lesson.choose('token', token);
    await lesson.choose('config', config);
    await lesson.predict(outcome);
    await lesson.run();

    const recorded = recording.runs[token][config];
    expect(lesson.verdict()).toBe(`Right: it is ${outcome.toLowerCase()}.`);
    expect(lesson.answer()).toBe(
      outcome === 'Accepted' ? '200 Accepted' : `401 Refused: ${recorded.reason}`,
    );
    expect(lesson.setup()).toBe(recording[config].replace(/\s+/g, ' '));
  });

  it('asks again when the token changes', async () => {
    const lesson = await render();
    await lesson.predict('Refused');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said refused. It is accepted.');

    await lesson.choose('token', 'changed');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('?');
    expect(lesson.token()[0]).toBe('sub "ben"');
    expect(lesson.token()[5]).toBe('changed after signing');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.doneWhen()).toContain('payroll-api: refused');
    expect(lesson.solutionCode()).toEqual([recording.dependency, recording.tokens]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('Refused');
    expect(progress.isDone('what-a-token-proves')).toBe(false);

    await lesson.run();

    expect(progress.isDone('what-a-token-proves')).toBe(true);
  });
});
