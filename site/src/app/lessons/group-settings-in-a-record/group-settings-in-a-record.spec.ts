import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { GroupSettingsInARecord } from './group-settings-in-a-record';
import recording from './recording.json';

const slug = 'group-settings-in-a-record';

async function render() {
  const fixture = TestBed.createComponent(GroupSettingsInARecord);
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
    file: (name: string) => click(`input[name="line"][value="${name}"]`),
    record: (version: string) => click(`input[name="record"][value="${version}"]`),
    fileShown: () => host.querySelector('.file code')?.textContent,
    parts: () => [...host.querySelectorAll('.parts li')].map(clean),
    status: () => clean(host.querySelector('.status')),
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

const RIGHT = 'It starts, with 0 books';

describe('Group settings in a record', () => {
  afterEach(() => localStorage.clear());

  it('shows the file with the typo and an unfilled record before the run', async () => {
    const lesson = await render();

    expect(lesson.fileShown()).toBe(recording.files.typo);
    expect(lesson.parts()).toEqual(['name ?', 'maxBooks ?']);
    expect(lesson.status()).toBe('Not started yet');
    expect(lesson.result()).toBe('');
  });

  it('starts with 0 books on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: it starts, with 0 books.');
    expect(lesson.parts()).toEqual(['name Corner Books', 'maxBooks 0']);
    expect(lesson.status()).toContain(`/shop answers ${recording.starts[0].answer}`);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['It starts, with 5 books', 'It does not start'])('corrects “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it starts, with 0 books.');
  });

  it('then starts every file with both records', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    await lesson.run();

    for (const start of recording.starts) {
      await lesson.file(start.file);
      await lesson.record(start.checked ? 'checked' : 'plain');

      expect(lesson.fileShown()).toBe(recording.files[start.file as 'typo']);
      expect(lesson.code()).toContain(start.checked ? recording.checked : recording.plain);
      if (start.problem) {
        expect(lesson.parts()).toEqual(['name –', 'maxBooks –']);
        expect(lesson.status()).toContain('Did not start');
        expect(lesson.status()).toContain(start.problem.property);
        expect(lesson.status()).toContain(start.problem.reason);
      } else {
        expect(lesson.status()).toContain('Started');
        expect(lesson.status()).toContain(`/shop answers ${start.answer}`);
      }
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.files.typo,
      recording.plain,
      recording.application,
      recording.controller,
    ]);
    expect(lesson.solutionCode()).toEqual([
      recording.solutionProperties,
      recording.solutionSettings,
      recording.solutionApplication,
      recording.solution,
    ]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const typo = recording.starts.find(({ checked, file }) => !checked && file === 'typo')!;
    expect(typo.problem).toBeNull();
    expect(typo.answer).toContain('up to 0 books');
  });
});
