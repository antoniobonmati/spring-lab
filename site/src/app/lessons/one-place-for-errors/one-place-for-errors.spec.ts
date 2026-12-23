import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OnePlaceForErrors } from './one-place-for-errors';
import recording from './recording.json';

const slug = 'one-place-for-errors';

async function render() {
  const fixture = TestBed.createComponent(OnePlaceForErrors);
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
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    errorClass: (version: string) => click(`input[name="version"][value="${version}"]`),
    send: (request: string) => click(`input[name="request"][value="${request}"]`),
    request: () => clean(host.querySelector('.asked code')),
    thrown: () => clean(host.querySelector('.thrown output')),
    handlers: () => all('.handlers li code'),
    catcher: () => all('.handlers li[data-catches] code'),
    status: () => clean(host.querySelector('.reply output')),
    reply: () => clean(host.querySelector('.reply')),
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

const YOURS = 'notFound(NotFoundException)';
const ANYTHING = 'anything(Exception)';
const INHERITED = 'ResponseEntityExceptionHandler';
const NOBODY = 'Spring’s usual handling';

describe('One place for errors', () => {
  afterEach(() => localStorage.clear());

  it('asks to delete, with the catch-all in place, and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.request()).toBe('DELETE /books/1');
    expect(lesson.handlers()).toEqual([YOURS, ANYTHING, NOBODY]);
    expect(lesson.thrown()).toBe('?');
    expect(lesson.catcher()).toEqual([]);
    expect(lesson.status()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('is taken by the catch-all on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(500);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 500.');
    expect(lesson.thrown()).toBe('HttpRequestMethodNotSupportedException');
    expect(lesson.catcher()).toEqual([ANYTHING]);
    expect(lesson.status()).toBe('500');
    expect(lesson.reply()).toContain('Something went wrong.');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each([404, 405])('corrects the guess %s', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 500.');
  });

  it('then sends every request to every error class', async () => {
    const lesson = await render();
    await lesson.predict(500);
    await lesson.run();

    for (const exchange of recording.exchanges) {
      await lesson.errorClass(exchange.version);
      await lesson.send(`${exchange.method} ${exchange.path}`);

      expect(lesson.request()).toBe(`${exchange.method} ${exchange.path}`);
      expect(lesson.thrown()).toBe(exchange.thrown);
      expect(lesson.status()).toBe(String(exchange.status));
      if (exchange.detail) expect(lesson.reply()).toContain(exchange.detail);
      const yours = exchange.thrown === 'NotFoundException';
      const catchers: Record<string, string> = {
        none: NOBODY,
        own: yours ? YOURS : NOBODY,
        all: yours ? YOURS : ANYTHING,
        base: yours ? YOURS : INHERITED,
      };
      expect(lesson.catcher()).toEqual([catchers[exchange.version]]);
    }
  });

  it('shows the recorded code of the chosen error class, and the recorded solution', async () => {
    const lesson = await render();
    const rest = [recording.books, recording.authors, recording.exception];

    expect(lesson.code()).toEqual([recording.all, ...rest]);
    expect(lesson.solutionCode()).toEqual([
      recording.solutionException,
      recording.solutionController,
      recording.solution,
    ]);

    await lesson.predict(500);
    await lesson.run();
    await lesson.errorClass('none');
    expect(lesson.code()).toEqual(rest);
    await lesson.errorClass('base');
    expect(lesson.code()).toEqual([recording.base, ...rest]);
  });
});
