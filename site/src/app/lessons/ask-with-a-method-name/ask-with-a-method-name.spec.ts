import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { AskWithAMethodName } from './ask-with-a-method-name';
import recording from './recording.json';

const slug = 'ask-with-a-method-name';
const RIGHT = 'The program does not start';

async function render() {
  const fixture = TestBed.createComponent(AskWithAMethodName);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  return {
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    method: (value: string) => click(`input[name="method"][value="${value}"]`),
    ask: (title: string) => click(`input[name="title"][value="${title}"]`),
    pieces: () => all('.pieces li'),
    rows: () => all('tbody tr'),
    status: () => clean(host.querySelector('.status')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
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

describe('Ask with a method name', () => {
  afterEach(() => localStorage.clear());

  it('shows the name in pieces, and not yet what becomes of it', async () => {
    const lesson = await render();

    expect(lesson.pieces()).toEqual(['find look for books', 'By where', 'Titel ?']);
    expect(lesson.status()).toBe('Not started yet');
    expect(lesson.verdict()).toBe('');
  });

  it('does not start on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: it does not start.');
    expect(lesson.pieces()[2]).toBe('Titel Book has no field titel');
    expect(lesson.status()).toBe(`Did not start ${recording.runs[2].problem}`);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['It answers an empty list', 'It answers 500'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: it does not start.');
    },
  );

  it('then finds what each good name asks for', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    await lesson.run();

    await lesson.method('findByTitle');
    expect(lesson.pieces()).toEqual([
      'find look for books',
      'By where',
      'Title the title is the one you pass',
    ]);
    expect(lesson.status()).toBe('Started GET /books?title=Dune answers: Dune');
    expect(lesson.rows()).toEqual(['1 Dune found', '2 Dune Messiah', '3 Emma']);
    expect(lesson.code()).toEqual([
      recording.code.findByTitle.repository,
      recording.code.findByTitle.controller,
    ]);

    await lesson.method('findByTitleContaining');
    expect(lesson.pieces().slice(2)).toEqual(['Title the title', 'Containing has yours inside']);
    expect(lesson.rows()).toEqual(['1 Dune found', '2 Dune Messiah found', '3 Emma']);
    expect(lesson.status()).toBe('Started GET /books?title=Dune answers: Dune, Dune Messiah');

    await lesson.ask('dune');
    expect(lesson.rows()).toEqual(['1 Dune', '2 Dune Messiah', '3 Emma']);
    expect(lesson.status()).toBe('Started GET /books?title=dune answers: an empty list');
  });

  it('shows the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([
      recording.solutionRepository,
      recording.solutionController,
    ]);
  });

  it('gives the answer that the recorded run bears out', () => {
    expect(recording.runs.find(({ method }) => method === 'findByTitel')!.started).toBe(false);
  });
});
