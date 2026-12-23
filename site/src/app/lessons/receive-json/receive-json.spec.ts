import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ReceiveJson } from './receive-json';
import recording from './recording.json';

const slug = 'receive-json';

async function render() {
  const fixture = TestBed.createComponent(ReceiveJson);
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
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    send: (name: string) => click(`input[name="body"][value="${name}"]`),
    body: () => host.querySelector('.body code')?.textContent,
    fields: () => all('.record li'),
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

const [misspelled] = recording.exchanges;

describe('Receive JSON', () => {
  afterEach(() => localStorage.clear());

  it('shows the misspelled body and nothing received before the run', async () => {
    const lesson = await render();

    expect(lesson.body()).toBe(misspelled.body);
    expect(lesson.fields()).toEqual(['title ?', 'pages ?']);
    expect(lesson.status()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('shows the missing title on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('Got null, 474 pages');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: Got null, 474 pages.');
    expect(lesson.fields()).toEqual(['title null', 'pages 474']);
    expect(lesson.status()).toBe('200');
    expect(lesson.reply()).toContain(misspelled.answer);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['400: bad request', 'Got Emma, 474 pages'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: Got null, 474 pages.');
  });

  it('then sends every other recorded body', async () => {
    const lesson = await render();
    await lesson.predict('Got null, 474 pages');
    await lesson.run();

    for (const exchange of recording.exchanges) {
      await lesson.send(exchange.name);

      expect(lesson.body()).toBe(exchange.body);
      expect(lesson.status()).toBe(String(exchange.status));
      if (exchange.answer) {
        expect(lesson.reply()).toContain(exchange.answer);
      } else {
        expect(lesson.fields()).toEqual(['title –', 'pages –']);
      }
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.book, recording.controller]);
    expect(lesson.solutionCode()).toEqual([
      recording.solutionPerson,
      recording.solution,
      recording.solutionBody,
    ]);
  });
});
