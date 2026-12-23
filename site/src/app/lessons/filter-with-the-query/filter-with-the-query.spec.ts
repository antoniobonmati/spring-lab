import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { FilterWithTheQuery } from './filter-with-the-query';
import recording from './recording.json';

const slug = 'filter-with-the-query';

async function render() {
  const fixture = TestBed.createComponent(FilterWithTheQuery);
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
    version: (value: string) => click(`input[name="version"][value="${value}"]`),
    address: (path: string) => click(`input[name="address"][value="${path}"]`),
    settings: () => host.querySelectorAll('app-setting').length,
    request: () => clean(host.querySelector('.request code')),
    status: () => clean(host.querySelector('.request output')),
    shelf: () => [...host.querySelectorAll('.shelf li b')].map(clean),
    returned: () => [...host.querySelectorAll('.shelf li[data-returned="true"] b')].map(clean),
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

describe('Filter with the query', () => {
  afterEach(() => localStorage.clear());

  it('shows the whole shelf and no response before the run', async () => {
    const lesson = await render();

    expect(lesson.shelf()).toEqual(recording.books.map(({ title }) => title));
    expect(lesson.returned()).toEqual([]);
    expect(lesson.request()).toBe('GET /books');
    expect(lesson.status()).toBe('?');
    expect(lesson.settings()).toBe(0);
    expect(lesson.result()).toBe('');
  });

  it('refuses /books on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('400: bad request');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 400.');
    expect(lesson.status()).toBe('400');
    expect(lesson.returned()).toEqual([]);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['All three books', 'An empty list'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 400.');
  });

  it.each(['required', 'optional'] as const)(
    'then replays every address with the %s parameter',
    async (version) => {
      const lesson = await render();
      await lesson.predict('400: bad request');
      await lesson.run();
      await lesson.version(version);

      for (const exchange of recording[version]) {
        await lesson.address(exchange.path);

        expect(lesson.request()).toBe(`GET ${exchange.path}`);
        expect(lesson.status()).toBe(String(exchange.status));
        expect(lesson.returned()).toEqual(exchange.titles ?? []);
      }
    },
  );

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.requiredController,
      recording.optionalController,
      recording.book,
    ]);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });
});
