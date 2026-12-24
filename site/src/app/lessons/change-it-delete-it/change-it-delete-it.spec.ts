import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ChangeItDeleteIt } from './change-it-delete-it';
import recording from './recording.json';

const slug = 'change-it-delete-it';

async function render() {
  const fixture = TestBed.createComponent(ChangeItDeleteIt);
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
    saves: (value: string) => click(`input[name="saves"][value="${value}"]`),
    followUp: (value: string) => click(`input[name="next"][value="${value}"]`),
    before: () => all('.before tbody tr'),
    after: () => all('.after tbody tr'),
    requests: () => all('.requests li'),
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

describe('Change it, delete it', () => {
  afterEach(() => localStorage.clear());

  it('shows Emma, and not yet what the request leaves', async () => {
    const lesson = await render();

    expect(lesson.before()).toEqual(['1 Emma']);
    expect(lesson.after()).toEqual(['?']);
    expect(lesson.requests()).toEqual(['PUT /books/1 ?']);
    expect(lesson.verdict()).toBe('');
  });

  it('adds a second book on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('Two books');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: two books.');
    expect(lesson.after()).toEqual(['1 Emma', '2 Emma, revised new']);
    expect(lesson.requests()).toEqual(['PUT /books/1 200']);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['One book, renamed', 'One book, still Emma'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: it holds two books.');
    },
  );

  it('then renames the found book, and deletes with 204 whether or not it was there', async () => {
    const lesson = await render();
    await lesson.predict('Two books');
    await lesson.run();

    await lesson.saves('found');
    expect(lesson.after()).toEqual(['1 Emma, revised changed']);
    expect(lesson.code()[0]).toBe(recording.found);

    await lesson.followUp('DELETE /books/99');
    expect(lesson.requests()).toEqual(['PUT /books/1 200', 'DELETE /books/99 204']);
    expect(lesson.after()).toEqual(['1 Emma, revised']);

    await lesson.followUp('DELETE /books/1');
    expect(lesson.requests()).toEqual(['PUT /books/1 200', 'DELETE /books/1 204']);
    expect(lesson.after()).toEqual(['no rows']);

    await lesson.saves('new');
    expect(lesson.after()).toEqual(['2 Emma, revised']);
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.new, recording.book]);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const [put] = recording.runs.find(({ saves }) => saves === 'new')!.steps;
    expect(put.rows.map(({ title }) => title)).toEqual(['Emma', 'Emma, revised']);
  });
});
