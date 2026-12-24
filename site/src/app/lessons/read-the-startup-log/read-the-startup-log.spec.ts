import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ReadTheStartupLog } from './read-the-startup-log';
import recording from './recording.json';

const slug = 'read-the-startup-log';

async function render() {
  const fixture = TestBed.createComponent(ReadTheStartupLog);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (element: HTMLElement | null | undefined) => {
    element?.click();
    await fixture.whenStable();
  };
  const lines = (copy: number) => [
    ...host.querySelectorAll<HTMLButtonElement>(`.terminal:nth-of-type(${copy}) li button`),
  ];
  return {
    all,
    predict: (guess: string) =>
      click(host.querySelector<HTMLElement>(`input[name="prediction"][value="${guess}"]`)),
    run: () => click(host.querySelector<HTMLElement>('.run')),
    messages: (copy: number) =>
      [...host.querySelectorAll(`.terminal:nth-of-type(${copy}) .message`)].map(
        (message) => message.textContent,
      ),
    press: (copy: number, line: number) => click(lines(copy)[line]),
    lines,
    meanings: () => all('.meaning'),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    result: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () =>
      [...host.querySelectorAll('[aria-labelledby="code-title"] app-code-sample code')].map(
        (code) => code.textContent,
      ),
    wholeLine: () => host.querySelector('app-deep-dive app-code-sample code')?.textContent,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details app-code-sample code')].map(
        (code) => code.textContent,
      ),
  };
}

const messagesOf = (entries: readonly { message: string }[]) =>
  entries.map((entry) => entry.message);

describe('Read the startup log', () => {
  afterEach(() => localStorage.clear());

  it('shows the recorded log of the first copy, and nothing of the second', async () => {
    const lesson = await render();

    expect(lesson.messages(1)).toEqual(messagesOf(recording.first));
    expect(lesson.messages(2)).toEqual([]);
    expect(lesson.result()).toBe('');
    expect(lesson.meanings()).toEqual([]);
  });

  it('shows the second log on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('It stops with an error');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: it stops with an error.');
    expect(lesson.messages(2)).toEqual(messagesOf(recording.second));
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['It starts on port 8081', 'Both use port 8080'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: it stops with an error.');
    },
  );

  it('explains every line of both logs when pressed, one at a time', async () => {
    const lesson = await render();
    await lesson.predict('It stops with an error');
    await lesson.run();

    for (const [copy, entries] of [recording.first, recording.second].entries()) {
      for (const line of entries.keys()) {
        await lesson.press(copy + 1, line);
        expect(lesson.meanings(), entries[line].message).toHaveLength(1);
        expect(lesson.meanings()[0]).not.toBe('');
        expect(lesson.lines(copy + 1)[line].getAttribute('aria-expanded')).toBe('true');
      }
    }

    await lesson.press(2, recording.second.length - 1);
    expect(lesson.meanings()).toEqual([]);
  });

  it('shows the recorded class, one whole line and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.application]);
    expect(lesson.wholeLine()).toBe(recording.wholeLine);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const error = recording.second.find(({ level }) => level === 'ERROR')!;
    expect(error.message).toContain('Port 8080 was already in use');
  });
});
