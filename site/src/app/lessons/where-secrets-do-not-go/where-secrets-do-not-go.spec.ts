import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { WhereSecretsDoNotGo } from './where-secrets-do-not-go';
import recording from './recording.json';

const slug = 'where-secrets-do-not-go';

async function render() {
  const fixture = TestBed.createComponent(WhereSecretsDoNotGo);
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
    line: (value: string) => click(`input[name="line"][value="${value}"]`),
    variable: (name: string) => click(`input[name="variable"][value="${name || 'none'}"]`),
    file: () => clean(host.querySelector('.file .holds')),
    server: () => clean(host.querySelector('.server .holds')),
    used: () => [...host.querySelectorAll('.place[data-used] h3')].map(clean),
    program: () => clean(host.querySelector('.program')),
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
    text: () => host.textContent ?? '',
  };
}

const RIGHT = 'The variable’s key';
const FILE = 'In your code';
const SERVER = 'On the server';

describe('Where secrets do not go', () => {
  afterEach(() => localStorage.clear());

  it('shows both places and nothing the program does before the run', async () => {
    const lesson = await render();

    expect(lesson.file()).toBe(recording.line);
    expect(lesson.server()).toBe(`SHOP_PAYMENTKEY=${recording.value}`);
    expect(lesson.used()).toEqual([]);
    expect(lesson.program()).toBe('Not started yet');
    expect(lesson.result()).toBe('');
  });

  it('uses the variable on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: the variable’s key.');
    expect(lesson.used()).toEqual([SERVER]);
    expect(lesson.program()).toContain('/payments answers Ready to take payments');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['change-me, from the file', 'Neither: it does not start'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: the variable’s key.');
    },
  );

  it('then starts it in every recorded way', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    await lesson.run();

    for (const start of recording.starts) {
      await lesson.line(start.line ? 'line' : 'none');
      await lesson.variable(start.variable);

      expect(lesson.file()).toBe(start.line ? recording.line : 'no line for the key');
      expect(lesson.server()).toBe(
        start.variable ? `${start.variable}=${recording.value}` : 'no variable',
      );
      if (start.problem) {
        expect(lesson.program()).toContain('Did not start');
        expect(lesson.program()).toContain(start.problem);
        expect(lesson.used()).toEqual([]);
      } else {
        expect(lesson.program()).toContain(`/payments answers ${start.answer}`);
        expect(lesson.used()).toEqual([start.answer === 'Ready to take payments' ? SERVER : FILE]);
      }
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.line, recording.settings, recording.controller]);
    expect(lesson.solutionCode()).toEqual([recording.solution, recording.solutionApplication]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const asked = recording.starts.find(
      ({ line, variable }) => line && variable === 'SHOP_PAYMENTKEY',
    )!;
    expect(asked.answer).toBe('Ready to take payments');
  });
});
