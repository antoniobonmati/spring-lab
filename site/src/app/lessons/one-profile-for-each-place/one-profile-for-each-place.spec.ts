import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OneProfileForEachPlace } from './one-profile-for-each-place';
import recording from './recording.json';

const slug = 'one-profile-for-each-place';

async function render() {
  const fixture = TestBed.createComponent(OneProfileForEachPlace);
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
    profile: (name: string) => click(`input[name="profile"][value="${name || 'none'}"]`),
    layers: () => all('.layer .name'),
    held: () => all('.held li'),
    log: () => clean(host.querySelector('.log code')),
    answer: () => clean(host.querySelector('.reply output')),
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

const RIGHT = 'Corner Books takes real money';

describe('One profile for each place', () => {
  afterEach(() => localStorage.clear());

  it('shows both files and nothing the program has before the run', async () => {
    const lesson = await render();

    expect(lesson.layers()).toEqual(['application-prod.properties', 'application.properties']);
    expect(lesson.held()).toEqual(['shop.name ?', 'shop.payments ?']);
    expect(lesson.log()).toBe('?');
    expect(lesson.answer()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('keeps the name from the first file, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${RIGHT}.`);
    expect(lesson.held()).toEqual([
      'shop.name Corner Books from application.properties',
      'shop.payments real money from application-prod.properties',
    ]);
    expect(lesson.answer()).toBe(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['null takes real money', 'Corner Books takes test money'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe(`Not quite: ${RIGHT}.`);
    },
  );

  it('then starts with every recorded profile', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    await lesson.run();

    for (const start of recording.starts) {
      await lesson.profile(start.profile);

      expect(lesson.layers()).toEqual([
        ...(start.profile ? [`application-${start.profile}.properties`] : []),
        'application.properties',
      ]);
      expect(lesson.log()).toBe(start.log);
      expect(lesson.answer()).toBe(start.answer);
      expect(lesson.held()).toEqual(
        start.held.map(({ name, value, from }) => `${name} ${value} from ${from}`),
      );
    }
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.base,
      recording.prod,
      recording.settings,
      recording.controller,
    ]);
    expect(lesson.solutionCode()).toEqual([recording.solutionBase, recording.solutionDemo]);
  });
});
