import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OneFileThatRuns } from './one-file-that-runs';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(OneFileThatRuns);
  fixture.componentRef.setInput('slug', 'one-file-that-runs');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    settings: () => host.querySelectorAll('app-setting').length,
    place: () => clean(host.querySelector('.place h3')),
    found: () => clean(host.querySelector('.place [data-terms]')),
    reply: () => clean(host.querySelector('.reply')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () => host.querySelector('app-code-behind pre code')?.textContent,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const right = '500: the file cannot be read';

describe('One file that runs', () => {
  afterEach(() => localStorage.clear());

  it('shows the folders and no answer before the run', async () => {
    const lesson = await render();

    expect(lesson.place()).toBe('From its folders');
    expect(lesson.reply()).toBe('GET /terms ?');
    expect(lesson.code()).toBe(recording.file);
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays the jar that cannot read its own file', async () => {
    const lesson = await render();
    await lesson.predict('200, with the same text');
    await lesson.run();

    expect(lesson.verdict()).toBe(
      'You said “200, with the same text”. It answers 500: the file cannot be read.',
    );
    expect(lesson.place()).toBe('One file: shop.jar');
    expect(lesson.found()).toContain('BOOT-INF/classes/terms.txt');
    expect(lesson.reply()).toContain('500');
    expect(lesson.reply()).toContain(recording.runs.fileFromJar.error);
  });

  it.each([
    { reading: 'file', from: 'folders', status: '200' },
    { reading: 'content', from: 'folders', status: '200' },
    { reading: 'content', from: 'jar', status: '200' },
  ])('answers $status reading the $reading from the $from', async ({ reading, from, status }) => {
    const lesson = await render();
    await lesson.predict(right);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: 500, the file cannot be read.');

    await lesson.choose('reading', reading);
    await lesson.choose('from', from);

    expect(lesson.reply()).toBe(`GET /terms ${status} ${recording.terms}`);
    expect(lesson.code()).toBe(reading === 'file' ? recording.file : recording.content);
    expect(lesson.place()).toBe(from === 'jar' ? 'One file: shop.jar' : 'From its folders');
  });

  it('ends with a solution made of the recorded controller', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(right);
    expect(TestBed.inject(Progress).isDone('one-file-that-runs')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('one-file-that-runs')).toBe(true);
  });
});
