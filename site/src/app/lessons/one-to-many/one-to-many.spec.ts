import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OneToMany } from './one-to-many';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(OneToMany);
  fixture.componentRef.setInput('slug', 'one-to-many');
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
    result: () => clean(host.querySelector('.replay .status')),
    /** Every statement and error of the run, with the transaction it ran in, if any. */
    timeline: () =>
      [...host.querySelectorAll('.moment')].map((moment) => [
        clean(moment.closest('.transaction')?.querySelector('.name') ?? null),
        clean(moment),
      ]),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const sql = (run: keyof typeof recording.runs) =>
  recording.runs[run].events.filter((event) => event.kind === 'sql').map((event) => event.text);

describe('One to many', () => {
  afterEach(() => localStorage.clear());

  it('asks for a prediction before anything happens', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.service]);
    expect(lesson.result()).toBe('Not run yet.');
    expect(lesson.timeline()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('runs both queries inside the transaction of the service', async () => {
    const lesson = await render();

    await lesson.predict('3');
    await lesson.run();

    const inside = 'Transaction of OrderService.countLines';
    expect(lesson.result()).toBe('It gave 3.');
    expect(lesson.timeline()).toEqual(sql('service').map((statement) => [inside, statement]));
    expect(lesson.verdict()).toBe('Right: 3.');
    expect(lesson.answer()).toContain('The transaction was still open');
  });

  it('runs the second query after the transaction, in the controller', async () => {
    const lesson = await render();
    await lesson.choose('controller');
    expect(lesson.code()).toEqual([recording.controller]);

    await lesson.predict('An exception');
    await lesson.run();

    const [order, lines] = sql('controller');
    expect(lesson.result()).toBe('It gave 3.');
    expect(lesson.timeline()).toEqual([
      ['Transaction of SimpleJpaRepository.findById', order],
      ['', lines],
    ]);
    expect(lesson.verdict()).toBe('You said “An exception”. It gave 3.');
    expect(lesson.answer()).toContain('open-in-view');
  });

  it.each([
    { variant: 'noOpenInView', code: [recording.controller, recording.noOpenInView] },
    { variant: 'startup', code: [recording.startup] },
  ] as const)('shows the exception with $variant', async ({ variant, code }) => {
    const lesson = await render();
    await lesson.choose(variant);
    expect(lesson.code()).toEqual(code);

    await lesson.predict('An exception');
    await lesson.run();

    expect(lesson.result()).toBe('It threw an exception.');
    expect(lesson.timeline().map(([, statement]) => statement)).toEqual([
      ...sql(variant),
      recording.runs[variant].error,
    ]);
    expect(lesson.verdict()).toBe('Right: an exception.');
  });

  it('asks again when the place changes', async () => {
    const lesson = await render();
    await lesson.predict('3');
    await lesson.run();

    await lesson.choose('startup');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.result()).toBe('Not run yet.');
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.noOpenInView,
      recording.migration,
      recording.book,
      recording.review,
      recording.bookPage,
      recording.bookService,
      recording.bookController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('0');
    expect(TestBed.inject(Progress).isDone('one-to-many')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('one-to-many')).toBe(true);
  });
});
