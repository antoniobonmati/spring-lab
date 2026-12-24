import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { TestAnEndpoint } from './test-an-endpoint';
import recording from './recording.json';

const slug = 'test-an-endpoint';

async function render() {
  const fixture = TestBed.createComponent(TestAnEndpoint);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const codes = (selector: string) =>
    [...host.querySelectorAll(selector)].map((code) => code.textContent);
  return {
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    all,
    text: (selector: string) => clean(host.querySelector(selector)),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    code: () => codes('[aria-labelledby="code-title"] app-code-sample code'),
    solutionCode: () => codes('app-build-it details app-code-sample code'),
  };
}

describe('Test an endpoint', () => {
  afterEach(() => localStorage.clear());

  it('shows that nothing is running, and not yet what the test says', async () => {
    const lesson = await render();

    expect(lesson.text('.port')).toBe('localhost:8080 nothing is running');
    expect(lesson.text('.inside')).toBe('Inside the test ?');
    expect(lesson.all('app-test-run li')).toEqual(['findsBookOne ?']);
    expect(lesson.verdict()).toBe('');
  });

  it('passes on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('It passes');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: it passes.');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 1, Failures: 0');
    expect(lesson.text('.inside')).toBe(
      'Inside the test MockMvcTester → your application no server, no port',
    );
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['It fails: nobody answers', 'It waits for you to start the program'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: it passes.');
    },
  );

  it('then shows that only the test of the title finds the broken method', async () => {
    const lesson = await render();
    await lesson.predict('It passes');
    await lesson.run();

    await lesson.choose('method', 'broken');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 1, Failures: 0');
    await lesson.choose('checks', 'title');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 1, Failures: 1');
    expect(lesson.text('app-test-run li span')).toContain('to contain: "Emma"');
    expect(lesson.code()).toEqual([recording.title, recording.broken]);

    await lesson.choose('method', 'works');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 1, Failures: 0');
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.status, recording.works]);
    expect(lesson.solutionCode()).toEqual([recording.solution, recording.solutionTest]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const asked = recording.runs.find(
      ({ method, checks }) => method === 'works' && checks === 'status',
    )!;
    expect(asked.result.failure).toBe('');
  });
});
