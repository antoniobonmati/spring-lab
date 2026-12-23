import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { MoveItToASettingsFile } from './move-it-to-a-settings-file';
import recording from './recording.json';

const slug = 'move-it-to-a-settings-file';

async function render() {
  const fixture = TestBed.createComponent(MoveItToASettingsFile);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    restart: (how: string) => click(`input[name="restart"][value="${how}"]`),
    steps: () => [...host.querySelectorAll('.timeline li')].map(clean),
    answers: () => [...host.querySelectorAll('.timeline output')].map(clean),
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

describe('Move it to a settings file', () => {
  afterEach(() => localStorage.clear());

  it('shows what you do, and only the first answer, before the run', async () => {
    const lesson = await render();

    expect(lesson.steps()).toHaveLength(5);
    expect(lesson.steps()[0]).toContain(recording.first);
    expect(lesson.steps()[2]).toContain(recording.changed);
    expect(lesson.answers()).toEqual([recording.started, '?', '?']);
    expect(lesson.result()).toBe('');
  });

  it('still says Hello after the save, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('Hello!');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: still Hello!');
    expect(lesson.answers()).toEqual([recording.started, recording.saved, recording.restarted]);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['Good morning!', 'An error'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: still Hello!');
  });

  it('then starts it again in other ways', async () => {
    const lesson = await render();
    await lesson.predict('Hello!');
    await lesson.run();

    await lesson.restart('argument');
    expect(lesson.steps()[3]).toContain(recording.argument);
    expect(lesson.answers()).toEqual([recording.started, recording.saved, recording.argued]);

    await lesson.restart('deleted');
    expect(lesson.answers()).toEqual([recording.started, recording.saved, 'nothing: no program']);
    expect(lesson.steps()[4]).toContain(recording.problem);

    await lesson.restart('again');
    expect(lesson.answers()[2]).toBe(recording.restarted);
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.first, recording.controller]);
    expect(lesson.solutionCode()).toEqual([recording.solutionProperties, recording.solution]);
  });
});
