import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { LetTheBrowserIn } from './let-the-browser-in';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(LetTheBrowserIn);
  fixture.componentRef.setInput('slug', 'let-the-browser-in');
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
    callers: () =>
      [...host.querySelectorAll('.caller')].map((caller) =>
        [...caller.querySelectorAll('.where, p')].map(clean),
      ),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const script = 'Only the script';
const shopAndScript = 'The shop and the script';

const shop = 'Page on https://shop.example';
const other = 'Page on https://other.example';
const terminal = 'A script, no browser';
const refused = ['Asks first: 401', 'GET: not sent', 'No orders'];
const scripted = [terminal, 'GET: 200', 'Gets the orders'];

const variants = [
  {
    variant: 'none',
    code: recording.controller,
    guess: script,
    callers: [[shop, ...refused], [other, ...refused], scripted],
    says: 'carries no password',
  },
  {
    variant: 'annotated',
    code: recording.annotatedController,
    guess: script,
    callers: [[shop, ...refused], [other, ...refused], scripted],
    says: 'behind the security filters',
  },
  {
    variant: 'rules',
    code: recording.shopMayCall,
    guess: shopAndScript,
    callers: [
      [shop, 'Asks first: 200', 'GET: 200', 'Gets the orders'],
      [other, 'Asks first: 403', 'GET: not sent', 'No orders'],
      scripted,
    ],
    says: 'before asking anybody to sign in',
  },
] as const;

describe('Let the browser in', () => {
  afterEach(() => localStorage.clear());

  it('shows the three callers before they ask', async () => {
    const lesson = await render();

    expect(lesson.callers()).toEqual([
      [shop, '?'],
      [other, '?'],
      [terminal, '?'],
    ]);
    expect(lesson.code()).toBe(recording.controller);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays who gets the orders: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict(recorded.guess);
    await lesson.run();

    expect(lesson.callers()).toEqual(recorded.callers);
    const who = recorded.guess === script ? 'only the script gets' : 'the shop and the script get';
    expect(lesson.verdict()).toBe(`Right: ${who} the orders.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another application', async () => {
    const lesson = await render();
    await lesson.choose('annotated');
    await lesson.predict(shopAndScript);
    await lesson.run();
    expect(lesson.verdict()).toBe(
      'You said “The shop and the script”. Only the script gets the orders.',
    );

    await lesson.choose('rules');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded file', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.bookRules]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('All three');
    expect(TestBed.inject(Progress).isDone('let-the-browser-in')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('let-the-browser-in')).toBe(true);
  });
});
