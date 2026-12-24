import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { SaveYourFirstRow } from './save-your-first-row';

const slug = 'save-your-first-row';

async function render() {
  const fixture = TestBed.createComponent(SaveYourFirstRow);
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
    database: (value: string) => click(`input[name="database"][value="${value}"]`),
    saved: () => all('.first tbody tr'),
    left: () => all('.second tbody tr'),
    answer: () => clean(host.querySelector('.second output')),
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

describe('Save your first row', () => {
  afterEach(() => localStorage.clear());

  it('shows the saved row, and not yet what is left after the restart', async () => {
    const lesson = await render();

    expect(lesson.saved()).toEqual(['1 Dune']);
    expect(lesson.left()).toEqual(['?']);
    expect(lesson.answer()).toBe('?');
    expect(lesson.verdict()).toBe('');
  });

  it('finds the table empty on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('An empty list');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: an empty list.');
    expect(lesson.left()).toEqual(['no rows']);
    expect(lesson.answer()).toBe('[]');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['The list with Dune', 'An error'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is an empty list.');
  });

  it('then keeps the book when the database is a file', async () => {
    const lesson = await render();
    await lesson.predict('An empty list');
    await lesson.run();

    await lesson.database('file');
    expect(lesson.left()).toEqual(['1 Dune']);
    expect(lesson.answer()).toBe(recording.runs[1].after);
    expect(lesson.code()).toContain(recording.fileSettings);

    await lesson.database('memory');
    expect(lesson.left()).toEqual(['no rows']);
    expect(lesson.code()).not.toContain(recording.fileSettings);
  });

  it('shows the recorded code, statements and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.book,
      recording.repository,
      recording.controller,
      recording.newBook,
    ]);
    expect(lesson.solutionCode()).toEqual([
      recording.dependencies,
      recording.solutionMember,
      recording.solutionNewMember,
      recording.solutionRepository,
      recording.solutionController,
    ]);
  });

  it('gives the answer that the recorded run bears out', () => {
    expect(recording.runs.find(({ database }) => database === 'memory')!.after).toBe('[]');
  });
});
