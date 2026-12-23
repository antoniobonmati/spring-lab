import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { TwoBeansOfOneType } from './two-beans-of-one-type';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(TwoBeansOfOneType);
  fixture.componentRef.setInput('slug', 'two-beans-of-one-type');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const checked = (name: string) =>
    host.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value;
  return {
    setup: () => [checked('primary'), checked('asks')],
    set: async (primary: string, asks: string) => {
      await click(`input[name="primary"][value="${primary}"]`);
      await click(`input[name="asks"][value="${asks}"]`);
    },
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    primaryBeans: () => all('.bean:has(.primary) b'),
    injected: () => all('.bean.chosen b'),
    checkout: () => clean(host.querySelector('.checkout output')),
    failure: () => clean(host.querySelector('.checkout .failure')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () => [...host.querySelectorAll('app-code-behind code')].map((code) => code.textContent),
    marked: () => all('app-code-behind mark'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionMarks: () => all('app-build-it mark'),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const named = 'NamedCheckout(PaymentGateway stripe)';
const plain = 'PlainCheckout(PaymentGateway gateway)';
const qualified = 'QualifiedCheckout(@Qualifier("stripe") PaymentGateway gateway)';

// What the recording holds for each combination, written out. An empty bean: no start.
const combinations = [
  { primary: 'plain', asks: 'stripe', bean: 'stripe', marks: [named], why: 'bean names' },
  { primary: 'plain', asks: 'gateway', bean: '', marks: [plain], why: 'refuses to guess' },
  { primary: 'plain', asks: 'qualifier', bean: 'stripe', marks: [qualified], why: 'only stripe' },
  {
    primary: 'primary',
    asks: 'stripe',
    bean: 'paypal',
    marks: ['@Primary', named],
    why: '@Primary is checked before the parameter name',
  },
  {
    primary: 'primary',
    asks: 'gateway',
    bean: 'paypal',
    marks: ['@Primary', plain],
    why: 'the default of the two',
  },
  {
    primary: 'primary',
    asks: 'qualifier',
    bean: 'stripe',
    marks: ['@Primary', qualified],
    why: 'only stripe',
  },
] as const;

describe('Two beans of one type', () => {
  afterEach(() => localStorage.clear());

  it('starts with a primary PayPal and a parameter called stripe, and shows no result', async () => {
    const lesson = await render();

    expect(lesson.setup()).toEqual(['primary', 'stripe']);
    expect(lesson.primaryBeans()).toEqual(['paypal']);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.injected()).toEqual([]);
    expect(lesson.checkout()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it.each(combinations)('replays $primary with $asks', async (recorded) => {
    const lesson = await render();
    await lesson.set(recorded.primary, recorded.asks);
    const answer = recorded.bean || 'It does not start';
    await lesson.predict(answer);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.bean || 'it does not start'}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.injected()).toEqual(recorded.bean ? [recorded.bean] : []);
    expect(lesson.checkout()).toBe(recorded.bean || 'nothing');
    expect(lesson.failure()).toBe(
      recorded.bean ? '' : recording.runs[`${recorded.primary}-${recorded.asks}`].error,
    );
    expect(lesson.marked()).toEqual(recorded.marks);
    expect(lesson.code()).toEqual([
      recording.gateways[recorded.primary],
      recording.checkouts[recorded.asks],
    ]);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict('stripe');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said stripe. Checkout got paypal.');

    await lesson.set('plain', 'gateway');
    await lesson.predict('paypal');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said paypal. The application does not start.');
  });

  it('asks for a new prediction when a declaration changes', async () => {
    const lesson = await render();
    await lesson.predict('paypal');
    await lesson.run();

    await lesson.set('plain', 'stripe');

    expect(lesson.primaryBeans()).toEqual([]);
    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.result()).toBe('');
    expect(lesson.injected()).toEqual([]);
    expect(lesson.checkout()).toBe('?');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: add @Primary to the English bean.');
    expect(lesson.doneWhen()).toContain('Hola, then Hello, then Hola again');
    expect(lesson.solutionCode()).toEqual([recording.greeters, recording.greetController]);
    expect(lesson.solutionMarks()).toEqual(['@Primary', '@Qualifier("spanish")']);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('stripe');
    expect(progress.isDone('two-beans-of-one-type')).toBe(false);

    await lesson.run();

    expect(progress.isDone('two-beans-of-one-type')).toBe(true);
  });
});
