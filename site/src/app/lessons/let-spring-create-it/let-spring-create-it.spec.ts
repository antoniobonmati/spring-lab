import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { LetSpringCreateIt } from './let-spring-create-it';
import recording from './recording.json';

const slug = 'let-spring-create-it';

async function render() {
  const fixture = TestBed.createComponent(LetSpringCreateIt);
  fixture.componentRef.setInput('slug', slug);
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
    all,
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    kept: () => all('.spring li'),
    printed: () => all('.console li'),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    result: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () =>
      [...host.querySelectorAll('[aria-labelledby="code-title"] app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

describe('Let Spring create it', () => {
  afterEach(() => localStorage.clear());

  it('shows the program without the annotation before the run', async () => {
    const lesson = await render();

    expect(lesson.kept()).toEqual(recording.before.kept);
    expect(lesson.printed()).toEqual(recording.before.printed);
    expect(lesson.result()).toBe('');
  });

  it('shows the second Greeter on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('2');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 2.');
    expect(lesson.kept()[0]).toContain('Greeter');
    expect(lesson.kept()).toHaveLength(recording.after.kept.length);
    expect(lesson.printed()).toEqual(recording.after.printed);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['1', 'One for each request'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it makes 2, both while it starts.');
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.after.greeter, recording.controller]);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });
});
