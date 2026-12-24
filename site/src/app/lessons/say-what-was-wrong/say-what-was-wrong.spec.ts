import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { SayWhatWasWrong } from './say-what-was-wrong';
import recording from './recording.json';

const slug = 'say-what-was-wrong';

async function render() {
  const fixture = TestBed.createComponent(SayWhatWasWrong);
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
    choose: (version: string) => click(`input[name="program"][value="${version}"]`),
    broken: () => [...host.querySelectorAll('.broken li')].map(clean),
    status: () => clean(host.querySelector('.reply output')),
    contentType: () => clean(host.querySelector('.reply .type')),
    body: () => host.querySelector('.reply app-code-sample code')?.textContent,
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

const UNKNOWN = ['name is empty ?', 'age 12 is under 16 ?'];
const NOT_NAMED = ['name is empty not named', 'age 12 is under 16 not named'];
const NAMED = ['name is empty named', 'age 12 is under 16 named'];

describe('Say what was wrong', () => {
  afterEach(() => localStorage.clear());

  it('shows the two broken rules and no response before the run', async () => {
    const lesson = await render();

    expect(lesson.broken()).toEqual(UNKNOWN);
    expect(lesson.status()).toBe('?');
    expect(lesson.body()).toBeUndefined();
    expect(lesson.result()).toBe('');
  });

  it('names neither on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('Neither');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: neither.');
    expect(lesson.broken()).toEqual(NOT_NAMED);
    expect(lesson.status()).toBe('400');
    expect(JSON.parse(lesson.body()!)).toEqual(JSON.parse(recording.exchanges[0].body));
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['Both', 'Only the first'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it names neither.');
  });

  it('then shows what each version answers, and who is named', async () => {
    const lesson = await render();
    await lesson.predict('Neither');
    await lesson.run();

    for (const exchange of recording.exchanges) {
      await lesson.choose(exchange.version);

      expect(lesson.status()).toBe(String(exchange.status));
      expect(lesson.contentType()).toBe(`Content-Type: ${exchange.contentType}`);
      expect(JSON.parse(lesson.body()!)).toEqual(JSON.parse(exchange.body));
      expect(lesson.broken()).toEqual(exchange.version === 'handler' ? NAMED : NOT_NAMED);
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.member, recording.handled, recording.setting]);
    expect(lesson.solutionCode()).toEqual([recording.solutionBook, recording.solution]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const { body } = recording.exchanges.find(({ version }) => version === 'plain')!;
    expect(Object.keys(JSON.parse(body))).toEqual(['timestamp', 'status', 'error', 'path']);
  });
});
