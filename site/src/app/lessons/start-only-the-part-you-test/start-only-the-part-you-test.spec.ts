import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { StartOnlyThePartYouTest } from './start-only-the-part-you-test';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(StartOnlyThePartYouTest);
  fixture.componentRef.setInput('slug', 'start-only-the-part-you-test');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (start: string) => click(`input[name="start"][value="${start}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    settings: () => host.querySelectorAll('app-setting').length,
    parts: () => [...host.querySelectorAll('.parts li')].map(clean),
    results: () => [...host.querySelectorAll('app-test-run li')].map(clean),
    summary: () => clean(host.querySelector('app-test-run output')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () => host.querySelector('app-code-behind code')?.textContent,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const right = 'It fails before the test runs';

describe('Start only the part you test', () => {
  afterEach(() => localStorage.clear());

  it('shows the parts and the test before the run, without saying what happens', async () => {
    const lesson = await render();

    expect(lesson.parts()).toEqual([
      'BookController @RestController ?',
      'Errors @RestControllerAdvice ?',
      'BookService @Service ?',
      'BookRepository repository ?',
      'DataSource database ?',
    ]);
    expect(lesson.results()).toEqual(['anUnknownBookIs404 ?']);
    expect(lesson.summary()).toBe('?');
    expect(lesson.code()).toBe(recording.sliceTest);
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays the slice that does not start, and corrects the prediction', async () => {
    const lesson = await render();
    await lesson.predict('It passes: Spring puts in a fake service');
    await lesson.run();

    expect(lesson.verdict()).toBe(
      'You said “It passes: Spring puts in a fake service”. It fails before the test runs.',
    );
    expect(lesson.parts()).toContain('BookService @Service missing');
    expect(lesson.results()[0]).toContain('failed No qualifying bean of type');
    expect(lesson.summary()).toBe('Tests run: 1, Failures: 1');
  });

  it.each([
    { start: 'whole', service: 'started', database: 'started', code: recording.wholeTest },
    { start: 'standIn', service: 'stand-in', database: 'not started', code: recording.standInTest },
  ])('shows what started and the test for: $start', async ({ start, service, database, code }) => {
    const lesson = await render();
    await lesson.predict(right);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: it fails before the test runs.');

    await lesson.choose(start);

    expect(lesson.parts()).toContain(`BookService @Service ${service}`);
    expect(lesson.parts()).toContain(`DataSource database ${database}`);
    expect(lesson.results()).toEqual(['anUnknownBookIs404 passed']);
    expect(lesson.code()).toBe(code);
  });

  it('ends with a solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([recording.solutionTest, recording.solutionController]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(right);
    expect(TestBed.inject(Progress).isDone('start-only-the-part-you-test')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('start-only-the-part-you-test')).toBe(true);
  });

  it('gives the answer that the recorded run bears out', () => {
    const { result, parts } = recording.runs.slice;
    expect(result.failure).toContain('No qualifying bean');
    expect(parts.find(({ name }) => name === 'BookService')!.state).toBe('missing');
  });
});
