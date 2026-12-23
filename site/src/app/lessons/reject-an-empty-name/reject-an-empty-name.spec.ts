import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { RejectAnEmptyName } from './reject-an-empty-name';
import recording from './recording.json';

const slug = 'reject-an-empty-name';

async function render() {
  const fixture = TestBed.createComponent(RejectAnEmptyName);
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
    parameter: (version: string) => click(`input[name="parameter"][value="${version}"]`),
    send: (name: string) => click(`input[name="sent"][value="${name}"]`),
    body: () => host.querySelector('.request code')?.textContent,
    check: () => clean(host.querySelector('.check output')),
    method: () => clean(host.querySelector('.method output')),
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

const [empty] = recording.exchanges;

describe('Reject an empty name', () => {
  afterEach(() => localStorage.clear());

  it('shows the empty name and nothing about what happens before the run', async () => {
    const lesson = await render();

    expect(lesson.body()).toBe(empty.body);
    expect(lesson.check()).toBe('?');
    expect(lesson.method()).toBe('?');
    expect(lesson.status()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('lets the empty name through on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('“Welcome, !”');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: “Welcome, !”');
    expect(lesson.check()).toBe('not checked');
    expect(lesson.method()).toBe('called');
    expect(lesson.status()).toBe('200');
    expect(lesson.reply()).toContain('Welcome, !');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['400: bad request', '500: server error'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is “Welcome, !”');
  });

  it('then shows every recorded name with and without @Valid', async () => {
    const lesson = await render();
    await lesson.predict('“Welcome, !”');
    await lesson.run();

    for (const exchange of recording.exchanges) {
      await lesson.parameter(exchange.valid ? 'checked' : 'unchecked');
      await lesson.send(exchange.name);

      expect(lesson.body()).toBe(exchange.body);
      expect(lesson.status()).toBe(String(exchange.status));
      expect(lesson.method()).toBe(exchange.answer === null ? 'not called' : 'called');
      expect(lesson.check()).toBe(
        !exchange.valid ? 'not checked' : exchange.status === 200 ? 'kept' : 'broken',
      );
      expect(lesson.code()).toContain(exchange.valid ? recording.checked : recording.unchecked);
      if (exchange.answer) {
        expect(lesson.reply()).toContain(exchange.answer.replace(/\s+/g, ' '));
      }
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.starter, recording.guest, recording.unchecked]);
    expect(lesson.solutionCode()).toEqual([
      recording.starter,
      recording.solutionBook,
      recording.solution,
    ]);
  });
});
