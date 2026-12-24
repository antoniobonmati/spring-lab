import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { WhyNotJustUseNew } from './why-not-just-use-new';
import recording from './recording.json';

const slug = 'why-not-just-use-new';

async function render() {
  const fixture = TestBed.createComponent(WhyNotJustUseNew);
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
    marks: (program: number) => all(`.program:nth-of-type(${program}) output`),
    reply: () => all('.reply b'),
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
  };
}

describe('Why not just use new?', () => {
  afterEach(() => localStorage.clear());

  it('shows Greeter as edited and no controller before the run', async () => {
    const lesson = await render();

    expect(lesson.marks(1)).toEqual(['edited', '?', '?']);
    expect(lesson.marks(2)).toEqual(['edited', '?', '?']);
    expect(lesson.reply()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('marks the files of both programs on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('None');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: none.');
    expect(lesson.marks(1)).toEqual(['edited', 'untouched', 'untouched']);
    expect(lesson.marks(2)).toEqual(['edited', 'edited', 'edited']);
    expect(lesson.reply()).toEqual(recording.asked.answers);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['One', 'Both'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: none of them.');
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.asked.after.helloController,
      recording.asked.after.greeter,
      recording.made.before.helloController,
      recording.made.after.helloController,
    ]);
    expect(lesson.solutionCode()).toEqual([recording.solutionMark, recording.solution]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const { before, after } = recording.asked;
    expect(after.helloController).toBe(before.helloController);
    expect(after.byeController).toBe(before.byeController);
  });
});
