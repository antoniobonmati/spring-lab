import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ObjectInJsonOut } from './object-in-json-out';
import recording from './recording.json';

const slug = 'object-in-json-out';

async function render() {
  const fixture = TestBed.createComponent(ObjectInJsonOut);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    method: (value: string) => click(`input[name="method"][value="${value}"]`),
    settings: () => host.querySelectorAll('app-setting').length,
    fields: () => all('.json li code'),
    json: () => clean(host.querySelector('.raw')),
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

describe('Object in, JSON out', () => {
  afterEach(() => localStorage.clear());

  it('shows no JSON before the run', async () => {
    const lesson = await render();

    expect(lesson.fields()).toEqual([]);
    expect(lesson.json()).toBe('?');
    expect(lesson.settings()).toBe(0);
    expect(lesson.result()).toBe('');
  });

  it('shows four fields on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('4');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 4.');
    expect(lesson.json()).toBe(recording.isLong.received);
    expect(lesson.fields()).toEqual(['"id": 1', '"title": "Emma"', '"pages": 474', '"long": true']);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['2', '3'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it has 4.');
  });

  it('then renames the method and shows that recorded JSON', async () => {
    const lesson = await render();
    await lesson.predict('4');
    await lesson.run();

    await lesson.method('longRead');

    expect(lesson.json()).toBe(recording.longRead.received);
    expect(lesson.fields()).toEqual(['"id": 1', '"title": "Emma"', '"pages": 474']);
    expect(lesson.code()).toContain(recording.renamedBook);
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.newBook, recording.book, recording.controller]);
    expect(lesson.solutionCode()).toEqual([recording.solutionBook, recording.solution]);
  });
});
