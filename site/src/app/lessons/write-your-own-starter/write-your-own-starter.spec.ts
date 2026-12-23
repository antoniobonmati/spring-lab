import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WriteYourOwnStarter } from './write-your-own-starter';

async function render() {
  const fixture = TestBed.createComponent(WriteYourOwnStarter);
  fixture.componentRef.setInput('slug', 'write-your-own-starter');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const checked = (name: string) =>
    host.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value;
  return {
    setup: () => [checked('arrives'), checked('yours')],
    set: async (arrives: string, yours: string) => {
      await click(`input[name="arrives"][value="${arrives}"]`);
      await click(`input[name="yours"][value="${yours}"]`);
    },
    predict: (answer: string) => click(`input[name="prediction"][value="${answer}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    steps: () => all('.step'),
    status: () => clean(host.querySelector('.status')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    marked: () => all('app-code-behind mark'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const looksFindsNone = 'The starter looks for a Greeter and finds none';
const added = 'starterGreeter is registered';
const yoursRegistered = 'frenchGreeter, yours, is registered';
const looksFindsYours = 'The starter looks for a Greeter and finds yours';
const notAdded = 'starterGreeter is not registered';
const imported = '@Import(GreetingAutoConfiguration.class)';

// What the recording holds for each start, written out.
const starts = [
  {
    arrives: 'listed',
    yours: 'own',
    answer: 'Bonjour',
    steps: [yoursRegistered, looksFindsYours, notAdded],
    status: 'Starts, and /hello answers Bonjour',
    why: 'it stepped back',
    marks: ['@ConditionalOnMissingBean', 'Greeter frenchGreeter()'],
  },
  {
    arrives: 'listed',
    yours: 'none',
    answer: 'Hello',
    steps: [looksFindsNone, added],
    status: 'Starts, and /hello answers Hello',
    why: 'That is all a default is',
    marks: ['@ConditionalOnMissingBean'],
  },
  {
    arrives: 'imported',
    yours: 'own',
    answer: 'it does not start',
    steps: [looksFindsNone, added, yoursRegistered],
    status: `Does not start${recording.runs['imported-own'].error}`,
    why: 'registered before the class that imports it',
    marks: ['@ConditionalOnMissingBean', imported],
  },
  {
    arrives: 'imported',
    yours: 'none',
    answer: 'Hello',
    steps: [looksFindsNone, added],
    status: 'Starts, and /hello answers Hello',
    why: 'live for a long time',
    marks: ['@ConditionalOnMissingBean', imported],
  },
] as const;

describe('Write your own starter', () => {
  afterEach(() => localStorage.clear());

  it('starts on an imported starter beside your Greeter and shows no step', async () => {
    const lesson = await render();

    expect(lesson.setup()).toEqual(['imported', 'own']);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual(['?']);
    expect(lesson.status()).toBe('');
    expect(lesson.result()).toBe('');
  });

  it.each(starts)('replays the start $arrives with $yours', async (recorded) => {
    const lesson = await render();
    await lesson.set(recorded.arrives, recorded.yours);
    await lesson.predict(recorded.answer);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.answer}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.steps()).toEqual(recorded.steps);
    expect(lesson.status()).toBe(recorded.status);
    expect(lesson.code()).toEqual([
      recording.autoConfiguration,
      recording.imports,
      recording.apps[`${recorded.arrives}-${recorded.yours}`],
    ]);
    expect(lesson.marked()).toEqual(recorded.marks);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict('Bonjour');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said Bonjour. In fact, it does not start.');
  });

  it('asks for a new prediction when the setup changes', async () => {
    const lesson = await render();
    await lesson.predict('Hello');
    await lesson.run();

    await lesson.set('listed', 'own');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.steps()).toEqual(['?']);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: declare a Greeter of your own');
    expect(lesson.doneWhen()).toContain('Hello after step 1 and Bonjour after step 2');
    expect(lesson.solutionCode()).toEqual([
      recording.greeter,
      recording.autoConfiguration,
      recording.imports,
      recording.controller,
      recording.apps['listed-own'],
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('Hello');
    expect(progress.isDone('write-your-own-starter')).toBe(false);

    await lesson.run();

    expect(progress.isDone('write-your-own-starter')).toBe(true);
  });
});
