import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { CreatedNotJustOk } from './created-not-just-ok';
import recording from './recording.json';

const slug = 'created-not-just-ok';

async function render() {
  const fixture = TestBed.createComponent(CreatedNotJustOk);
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
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    method: (version: string) => click(`input[name="method"][value="${version}"]`),
    status: () => clean(host.querySelector('.response .status-line output')),
    location: () => clean(host.querySelector('.response .location dd')),
    body: () => clean(host.querySelector('.response .content dd')),
    follow: () => clean(host.querySelector('.follow')),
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

const [plain] = recording.exchanges;

describe('Created, not just OK', () => {
  afterEach(() => localStorage.clear());

  it('shows no response before the run', async () => {
    const lesson = await render();

    expect(lesson.status()).toBe('?');
    expect(lesson.location()).toBe('?');
    expect(lesson.body()).toBe('?');
    expect(lesson.follow()).toBe('');
    expect(lesson.result()).toBe('');
  });

  it('answers 200 on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(200);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: 200.');
    expect(lesson.status()).toBe('200 OK');
    expect(lesson.location()).toBe('none');
    expect(lesson.body()).toBe(plain.body);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each([201, 204])('corrects the guess %s', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it is 200.');
  });

  it('then shows every method, and follows the address of the last', async () => {
    const lesson = await render();
    await lesson.predict(200);
    await lesson.run();

    for (const exchange of recording.exchanges) {
      await lesson.method(exchange.version);

      expect(lesson.status()).toBe(
        `${exchange.status} ${exchange.status === 200 ? 'OK' : 'Created'}`,
      );
      expect(lesson.location()).toBe(exchange.location ?? 'none');
      expect(lesson.body()).toBe(exchange.body);
      expect(lesson.code()).toContain(recording[exchange.version as 'plain' | 'status' | 'entity']);
      if (exchange.location) {
        expect(lesson.follow()).toContain(`GET ${recording.follow.path}`);
        expect(lesson.follow()).toContain(recording.follow.body);
      } else {
        expect(lesson.follow()).toBe('');
      }
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.newBook, recording.book, recording.plain]);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });
});
