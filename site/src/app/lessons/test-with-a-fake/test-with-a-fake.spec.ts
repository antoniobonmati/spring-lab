import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { TestWithAFake } from './test-with-a-fake';
import recording from './recording.json';

const slug = 'test-with-a-fake';

async function render() {
  const fixture = TestBed.createComponent(TestWithAFake);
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

describe('Test with a fake', () => {
  afterEach(() => localStorage.clear());

  it('shows what the service asks, and not yet what the mock answers', async () => {
    const lesson = await render();

    expect(lesson.all('.talk li')).toEqual([
      'existsByTitle("Emma") ?',
      'save(Emma) ?',
      'count() ?',
    ]);
    expect(lesson.all('app-test-run li')).toEqual(['keepsTheBook ?']);
    expect(lesson.verdict()).toBe('');
  });

  it('counts 0 on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('0');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 0.');
    expect(lesson.all('.talk li')).toEqual([
      'existsByTitle("Emma") false',
      'save(Emma) nothing',
      'count() 0',
    ]);
    expect(lesson.text('app-test-run output')).toBe('Tests run: 1, Failures: 1');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['1', 'No number: a mock cannot run'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 0.');
  });

  it('then passes when the test asks about what the service did', async () => {
    const lesson = await render();
    await lesson.predict('0');
    await lesson.run();

    await lesson.choose('test', 'asks');
    expect(lesson.text('app-test-run output')).toBe('Tests run: 1, Failures: 0');
    expect(lesson.all('.talk li')).toHaveLength(2);

    await lesson.choose('test', 'told');
    expect(lesson.all('.talk li')).toEqual(['existsByTitle("Emma") true']);
    expect(lesson.text('app-test-run output')).toBe('Tests run: 1, Failures: 0');
    expect(lesson.code()).toEqual([recording.told, recording.service]);
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.counts, recording.service]);
    expect(lesson.solutionCode()).toEqual([
      recording.solutionMember,
      recording.solutionRepository,
      recording.solutionService,
      recording.solutionTest,
    ]);
  });
});
