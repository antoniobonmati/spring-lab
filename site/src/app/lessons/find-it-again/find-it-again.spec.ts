import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { FindItAgain } from './find-it-again';
import recording from './recording.json';

const slug = 'find-it-again';

async function render() {
  const fixture = TestBed.createComponent(FindItAgain);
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
    book: (value: string) => click(`input[name="book"][value="${value}"]`),
    ask: (path: string) => click(`input[name="path"][value="${path}"]`),
    steps: () => [...host.querySelectorAll('.building li')].map(clean),
    status: () => clean(host.querySelector('.response output')),
    body: () => clean(host.querySelector('.response .body')),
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

describe('Find it again', () => {
  afterEach(() => localStorage.clear());

  it('shows no response before the run', async () => {
    const lesson = await render();

    expect(lesson.status()).toBe('?');
    expect(lesson.steps()).toEqual(['Make an empty Book ?', 'Fill in id and title ?']);
    expect(lesson.verdict()).toBe('');
  });

  it('cannot build the book on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('500: server error');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 500.');
    expect(lesson.status()).toBe('500');
    expect(lesson.steps()).toEqual([
      `Make an empty Book failed: ${recording.runs[0].problem}`,
      'Fill in id and title never happens',
    ]);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['200, with Dune', '404: not found'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 500.');
  });

  it('then finds it with the empty constructor, and builds nothing for a missing row', async () => {
    const lesson = await render();
    await lesson.predict('500: server error');
    await lesson.run();

    await lesson.ask('/books/99');
    expect(lesson.status()).toBe('404');
    expect(lesson.steps()).toEqual([
      'Make an empty Book not needed',
      'Fill in id and title not needed',
    ]);

    await lesson.book('both');
    await lesson.ask('/books/1');
    expect(lesson.status()).toBe('200');
    expect(lesson.body()).toBe(recording.runs[1].answers[1].body);
    expect(lesson.steps()).toEqual(['Make an empty Book done', 'Fill in id and title done']);
    expect(lesson.code()[0]).toBe(recording.both);
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.one, recording.controller, recording.repository]);
    expect(lesson.solutionCode()).toEqual([recording.solutionMember, recording.solutionController]);
  });
});
