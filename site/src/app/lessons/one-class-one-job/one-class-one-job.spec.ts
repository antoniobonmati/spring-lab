import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OneClassOneJob } from './one-class-one-job';
import recording from './recording.json';

const slug = 'one-class-one-job';

async function render() {
  const fixture = TestBed.createComponent(OneClassOneJob);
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
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    classes: () => all('.class h3'),
    annotations: () => all('.class .labels'),
    answers: () => all('.response output'),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    result: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () =>
      [...host.querySelectorAll('[aria-labelledby="code-title"] app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details app-code-sample code')].map(
        (code) => code.textContent,
      ),
    buildIt: () => clean(host.querySelector('app-build-it')),
  };
}

describe('One class, one job', () => {
  afterEach(() => localStorage.clear());

  it('shows one class and its recorded answer before the run', async () => {
    const lesson = await render();

    expect(lesson.classes()).toEqual(['HelloController']);
    expect(lesson.annotations()).toEqual(['@RestController @GetMapping("/hello")']);
    expect(lesson.answers()).toEqual([recording.together.answer, '?']);
    expect(lesson.result()).toBe('');
  });

  it('splits the class on the run, with the same answer, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('Nothing from Spring');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: nothing from Spring.');
    expect(lesson.classes()).toEqual(['HelloController', 'Greeter']);
    expect(lesson.annotations()).toEqual([
      '@RestController @GetMapping("/hello")',
      'no annotation',
    ]);
    expect(lesson.answers()).toEqual([recording.together.answer, recording.split.answer]);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['An annotation', 'A line in HelloApplication'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: it needs nothing from Spring.');
    },
  );

  it('shows the recorded code, before and after', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.together.controller,
      recording.split.controller,
      recording.greeter,
    ]);
  });

  it('ends with a task to build, solved by the recorded code', async () => {
    const lesson = await render();

    expect(lesson.buildIt()).toContain('GuestList');
    expect(lesson.buildIt()).toContain(recording.together.answer);
    expect(lesson.solutionCode()).toEqual([recording.guestList, recording.solution]);
  });

  it('gives the answer that the recorded run bears out', () => {
    expect(recording.greeter).not.toContain('@');
    expect(recording.split.answer).toBe(recording.together.answer);
  });
});
