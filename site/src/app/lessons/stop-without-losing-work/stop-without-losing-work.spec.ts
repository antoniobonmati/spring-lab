import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { StopWithoutLosingWork } from './stop-without-losing-work';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(StopWithoutLosingWork);
  fixture.componentRef.setInput('slug', 'stop-without-losing-work');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (work: string) => click(`input[name="work"][value="${work}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    settings: () => host.querySelectorAll('app-setting').length,
    events: () => [...host.querySelectorAll('.events li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () => [...host.querySelectorAll('app-code-behind pre code')].map((c) => c.textContent),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const order = 'Ana sends an order';
const stop = 'The application is told to stop';
const waits = 'It waits for the work';
const atOnce = 'It does not wait';
const answers = 'The printer answers';
const written = 'The receipt is written';
const lost = 'The receipt is never written';
const ends = 'The application has ended';

describe('Stop without losing work', () => {
  afterEach(() => localStorage.clear());

  it('shows the order and the stop, without saying what happens', async () => {
    const lesson = await render();

    expect(lesson.events()).toEqual([order, 'The shop answers 202', stop, '?']);
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays the receipt lost on the shared pool', async () => {
    const lesson = await render();
    await lesson.predict('Yes: Spring Boot waits for it');
    await lesson.run();

    expect(lesson.verdict()).toBe(
      'You said “Yes: Spring Boot waits for it”. On the shared pool it is lost.',
    );
    expect(lesson.events()).toEqual([order, 'The shop answers 202', stop, atOnce, ends, lost]);
    expect(lesson.code()).toEqual([recording.sharedPool, recording.receipts]);
  });

  it.each([
    {
      work: 'async',
      events: [order, 'The shop answers 202', stop, waits, answers, written, ends],
      code: recording.async,
    },
    {
      work: 'inRequest',
      events: [order, stop, waits, answers, written, 'Ana gets 200', ends],
      code: recording.inRequest,
    },
    {
      work: 'immediate',
      events: [order, stop, atOnce, ends, lost, 'Ana gets no answer'],
      code: recording.inRequest,
    },
  ])('replays the events for: $work', async ({ work, events, code }) => {
    const lesson = await render();
    await lesson.predict('No: it is lost');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: on the shared pool it is lost.');

    await lesson.choose(work);

    expect(lesson.events()).toEqual(events);
    expect(lesson.code()[0]).toBe(code);
  });

  it('ends with a solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([
      recording.solutionApp,
      recording.solutionController,
      recording.solution,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('No: it is lost');
    expect(TestBed.inject(Progress).isDone('stop-without-losing-work')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('stop-without-losing-work')).toBe(true);
  });

  it('gives the answer that the recorded run bears out', () => {
    expect(recording.runs.sharedPool.written).toBe(false);
  });
});
