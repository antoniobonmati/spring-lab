import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { AnswerAGet } from './answer-a-get';
import recording from './recording.json';

const slug = 'answer-a-get';

async function render() {
  const fixture = TestBed.createComponent(AnswerAGet);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (element: HTMLElement | null | undefined) => {
    element?.click();
    await fixture.whenStable();
  };
  const others = () => [...host.querySelectorAll<HTMLElement>('app-setting label')];
  return {
    predict: (guess: string) =>
      click(host.querySelector<HTMLElement>(`input[name="prediction"][value="${guess}"]`)),
    run: () => click(host.querySelector<HTMLElement>('.run')),
    send: (request: string) =>
      click(host.querySelector<HTMLElement>(`input[name="request"][value="${request}"]`)),
    others: () => others().map(clean),
    request: () => clean(host.querySelector('.request code')),
    status: () => clean(host.querySelector('.response output')),
    response: () => clean(host.querySelector('.response')),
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

const request = ({ method, path }: { method: string; path: string }) => `${method} ${path}`;

describe('Answer a GET', () => {
  afterEach(() => localStorage.clear());

  it('shows the POST and no response before the run', async () => {
    const lesson = await render();

    expect(lesson.request()).toBe('POST /hello');
    expect(lesson.status()).toBe('?');
    expect(lesson.others()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('answers the POST with the recorded status, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('405: not that way');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 405.');
    expect(lesson.status()).toBe('405');
    expect(lesson.response()).toContain('Allow: GET');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['200: Hello!', '404: nothing there'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 405.');
  });

  it('then sends every other recorded request', async () => {
    const lesson = await render();
    await lesson.predict('405: not that way');
    await lesson.run();

    expect(lesson.others()).toEqual(recording.exchanges.map(request));
    for (const exchange of recording.exchanges) {
      await lesson.send(request(exchange));

      expect(lesson.request()).toBe(request(exchange));
      expect(lesson.status()).toBe(String(exchange.status));
      if (exchange.body) expect(lesson.response()).toContain(exchange.body);
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.controller]);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });
});
