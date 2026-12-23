import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { SetALimitOnWaiting } from './set-a-limit-on-waiting';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(SetALimitOnWaiting);
  fixture.componentRef.setInput('slug', 'set-a-limit-on-waiting');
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
    code: () => [...host.querySelectorAll('[setup] code')].map((code) => code.textContent),
    board: () =>
      [...host.querySelectorAll('.zone')].map((zone) =>
        [...zone.querySelectorAll('h3, li')].map(clean),
      ),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const silent = 'While the warehouse is silent';
const after = 'Only after it answers';

const variants = [
  {
    variant: 'noLimit',
    guess: 'When the warehouse answers',
    board: [[silent], [after, 'Ana /products/1 200', 'Ben /products/1 200', 'Cleo /about 200']],
    says: 'sets no time limit',
  },
  {
    variant: 'limit',
    guess: 'When the shop gives up',
    board: [[silent, 'Ana /products/1 503', 'Ben /products/1 503', 'Cleo /about 200'], [after]],
    says: 'the thread is free again',
  },
  {
    variant: 'virtual',
    guess: 'At once',
    board: [
      [silent, 'Cleo /about 200'],
      [after, 'Ana /products/1 200', 'Ben /products/1 200'],
    ],
    says: 'do not replace the limit',
  },
] as const;

describe('Set a limit on waiting', () => {
  afterEach(() => localStorage.clear());

  it('shows three customers waiting, and asks about the third', async () => {
    const lesson = await render();

    expect(lesson.board()).toEqual([
      ['Waiting', 'Ana /products/1 ?', 'Ben /products/1 ?', 'Cleo /about ?'],
    ]);
    expect(lesson.code()).toEqual([recording.runs.noLimit.properties.join('\n')]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays who was answered when: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual([recording.runs[recorded.variant].properties.join('\n')]);

    await lesson.predict(recorded.guess);
    await lesson.run();

    expect(lesson.board()).toEqual(recorded.board);
    expect(lesson.verdict()).toBe(`Right: Cleo is answered ${recorded.guess.toLowerCase()}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another shop', async () => {
    const lesson = await render();
    await lesson.predict('At once');
    await lesson.run();
    expect(lesson.verdict()).toBe(
      'You said “At once”. Cleo is answered when the warehouse answers.',
    );

    await lesson.choose('limit');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.properties,
      recording.slowController,
      recording.bookController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('At once');
    expect(TestBed.inject(Progress).isDone('set-a-limit-on-waiting')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('set-a-limit-on-waiting')).toBe(true);
  });
});
