import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { AValueFromThePath } from './a-value-from-the-path';
import recording from './recording.json';

const slug = 'a-value-from-the-path';

async function render() {
  const fixture = TestBed.createComponent(AValueFromThePath);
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
    send: (path: string) =>
      click(host.querySelector<HTMLElement>(`input[name="path"][value="${path}"]`)),
    others: () => others().map(clean),
    path: () => clean(host.querySelector('.path code')),
    slot: () => clean(host.querySelector('.slot output')),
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

describe('A value from the path', () => {
  afterEach(() => localStorage.clear());

  it('shows the path and no response before the run', async () => {
    const lesson = await render();

    expect(lesson.path()).toBe('GET /books/two');
    expect(lesson.slot()).toBe('?');
    expect(lesson.status()).toBe('?');
    expect(lesson.others()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('refuses the word on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('400: bad request');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 400.');
    expect(lesson.status()).toBe('400');
    expect(lesson.slot()).toBe('“two” is no int');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['Book number 0', '404: nothing there'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 400.');
  });

  it('then asks for every recorded path, and shows what the slot took', async () => {
    const lesson = await render();
    await lesson.predict('400: bad request');
    await lesson.run();

    expect(lesson.others()).toEqual(recording.exchanges.map(({ path }) => path));
    const slots = ['“two” is no int', 'id = 2', 'id = 42', 'no match', 'no match'];
    for (const [index, exchange] of recording.exchanges.entries()) {
      await lesson.send(exchange.path);

      expect(lesson.path()).toBe(`GET ${exchange.path}`);
      expect(lesson.status()).toBe(String(exchange.status));
      expect(lesson.slot()).toBe(slots[index]);
      if (exchange.body) expect(lesson.response()).toContain(exchange.body);
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.controller]);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });
});
