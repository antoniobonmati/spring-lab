import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { RememberTheAnswer } from './remember-the-answer';

async function render() {
  const fixture = TestBed.createComponent(RememberTheAnswer);
  fixture.componentRef.setInput('slug', 'remember-the-answer');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    when: () => host.querySelector<HTMLInputElement>('input[name="eviction"]:checked')?.value,
    choose: (when: string) => click(`input[name="eviction"][value="${when}"]`),
    predict: (price: number) => click(`input[name="prediction"][value="${price}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    moments: () =>
      [...host.querySelectorAll('.moments tbody tr')].map((row) =>
        [...row.children].map(clean).join(' | '),
      ),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

// What the recording holds for each way, written out.
const ways = [
  {
    when: 'atOnce',
    price: 10,
    wrong: 8,
    moments: [
      'The price is cached | 10 | 10',
      'Sale: change() returns | empty | 10',
      'Customer asks, told 10 from the database | 10 | 10',
      'Sale: commits | 10 stale | 8',
      'Customer asks, told 10 from the cache | 10 stale | 8',
    ],
    why: 'while the sale was still open',
  },
  {
    when: 'afterCommit',
    price: 8,
    wrong: 10,
    moments: [
      'The price is cached | 10 | 10',
      'Sale: change() returns | 10 | 10',
      'Customer asks, told 10 from the cache | 10 | 10',
      'Sale: commits | empty | 8',
      'Customer asks, told 8 from the database | 8 | 8',
    ],
    why: 'waited for the commit',
  },
] as const;

describe('Remember the answer', () => {
  afterEach(() => localStorage.clear());

  it('starts on the default and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.when()).toBe('atOnce');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.moments()).toEqual(['? | ? | ?']);
    expect(lesson.result()).toBe('');
    expect(lesson.code()).toEqual([recording.prices, recording.sale, recording.app]);
  });

  it.each(ways)('replays an eviction $when', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.when);
    await lesson.predict(recorded.price);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.price}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.moments()).toEqual(recorded.moments);
    expect(lesson.code()).toEqual([
      recording.prices,
      recording.sale,
      recorded.when === 'atOnce' ? recording.app : recording.afterCommit,
    ]);
  });

  it.each(ways)('corrects a wrong prediction for $when', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.when);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.price}.`);
  });

  it('asks for a new prediction when the eviction changes', async () => {
    const lesson = await render();
    await lesson.predict(8);
    await lesson.run();

    await lesson.choose('afterCommit');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.moments()).toEqual(['? | ? | ?']);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('on another thread');
    expect(lesson.doneWhen()).toContain('price now: 8');
    expect(lesson.solutionCode()).toEqual([
      recording.app,
      recording.prices,
      recording.afterCommit,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(8);
    expect(progress.isDone('remember-the-answer')).toBe(false);

    await lesson.run();

    expect(progress.isDone('remember-the-answer')).toBe(true);
  });
});
