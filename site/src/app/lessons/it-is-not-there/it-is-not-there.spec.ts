import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ItIsNotThere } from './it-is-not-there';
import recording from './recording.json';

const slug = 'it-is-not-there';

async function render() {
  const fixture = TestBed.createComponent(ItIsNotThere);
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
    method: (version: string) => click(`input[name="method"][value="${version}"]`),
    ask: (path: string) => click(`input[name="path"][value="${path}"]`),
    path: () => clean(host.querySelector('.asked code')),
    wanted: () => clean(host.querySelector('.shelf li[data-asked]')),
    does: () => clean(host.querySelector('.does output')),
    status: () => clean(host.querySelector('.response output')),
    body: () => clean(host.querySelector('.response .body')),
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

const DOES: Record<string, [string, string]> = {
  null: ['returns a Book', 'returns null'],
  optional: ['returns 200 with a Book', 'returns 404'],
  thrown: ['returns a Book', 'throws ResponseStatusException'],
};

describe('It is not there', () => {
  afterEach(() => localStorage.clear());

  it('asks for book 99 and shows no response before the run', async () => {
    const lesson = await render();

    expect(lesson.path()).toBe('GET /books/99');
    expect(lesson.wanted()).toBe('99 no book');
    expect(lesson.does()).toBe('?');
    expect(lesson.status()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('answers 200 with nothing on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('200, with nothing');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 200, with nothing.');
    expect(lesson.does()).toBe('returns null');
    expect(lesson.status()).toBe('200');
    expect(lesson.body()).toBe('no body at all');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['404: not found', '500: server error'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 200, with nothing.');
  });

  it('then shows every method with both books', async () => {
    const lesson = await render();
    await lesson.predict('200, with nothing');
    await lesson.run();

    for (const exchange of recording.exchanges) {
      await lesson.method(exchange.version);
      await lesson.ask(exchange.path);

      expect(lesson.path()).toBe(`GET ${exchange.path}`);
      expect(lesson.status()).toBe(String(exchange.status));
      expect(lesson.body()).toBe(exchange.body || 'no body at all');
      expect(lesson.does()).toBe(DOES[exchange.version][exchange.path === '/books/99' ? 1 : 0]);
      expect(lesson.code()).toContain(
        recording[exchange.version === 'null' ? 'nothing' : (exchange.version as 'thrown')],
      );
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.nothing, recording.setting]);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const asked = recording.exchanges.find(
      ({ version, path }) => version === 'null' && path === '/books/99',
    )!;
    expect(asked.body).toBe('');
  });
});
