import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhichSettingWins } from './which-setting-wins';

async function render() {
  const fixture = TestBed.createComponent(WhichSettingWins);
  fixture.componentRef.setInput('slug', 'which-setting-wins');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    extra: () => host.querySelector<HTMLInputElement>('input[name="extra"]:checked')?.value,
    choose: (extra: string) => click(`input[name="extra"][value="${extra}"]`),
    predict: (place: string) => click(`input[name="prediction"][value="${place}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    places: () => all('.layer b'),
    sources: () => all('.layer .source'),
    logged: () => clean(host.querySelector('.logged output')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const jar = 'plain file in the jar';
const prod = 'prod file in the jar';
const outside = 'plain file outside the jar';
const variable = 'GREETING variable';
const argument = '--greeting argument';

// What the recording holds for each setup, written out: before the run, and strongest first after.
const cases = [
  {
    extra: 'files',
    winner: outside,
    logged: 'Hello from the file outside',
    before: [jar, prod, outside],
    after: [outside, prod, jar],
    why: 'everything outside after it',
  },
  {
    extra: 'variable',
    winner: variable,
    logged: 'Hello from the environment',
    before: [jar, prod, outside, variable],
    after: [variable, outside, prod, jar],
    why: 'above every config file',
  },
  {
    extra: 'argument',
    winner: argument,
    logged: 'Hello from the command line',
    before: [jar, prod, outside, variable, argument],
    after: [argument, variable, outside, prod, jar],
    why: 'above the variable',
  },
] as const;

describe('Which setting wins?', () => {
  afterEach(() => localStorage.clear());

  it('starts with the three files and ranks nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.extra()).toBe('files');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.places()).toEqual([jar, prod, outside]);
    expect(lesson.sources()).toEqual([]);
    expect(lesson.logged()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it.each(cases)('replays the start with $extra', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.extra);
    expect(lesson.places()).toEqual(recorded.before);

    await lesson.predict(recorded.winner);
    await lesson.run();

    const run = recording.runs[recorded.extra];
    expect(lesson.verdict()).toBe(`Right: the ${recorded.winner}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.places()).toEqual(recorded.after);
    expect(lesson.sources()).toEqual(run.sources.map((source) => source.name));
    expect(lesson.logged()).toBe(recorded.logged);
    expect(lesson.code().slice(0, 3)).toEqual([
      recording.jarFiles['application.properties'].trim(),
      recording.jarFiles['application-prod.properties'].trim(),
      recording.outsideFiles['application.properties'].trim(),
    ]);
    for (const given of run.arguments) {
      expect(lesson.code()[3]).toContain(given);
    }
    for (const [name, value] of Object.entries(run.variables)) {
      expect(lesson.code()[3]).toContain(`${name}=${value}`);
    }
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict(prod);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said the ${prod}. It was the ${outside}.`);
  });

  it('asks for a new prediction when the setup changes', async () => {
    const lesson = await render();
    await lesson.predict(outside);
    await lesson.run();

    await lesson.choose('variable');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.sources()).toEqual([]);
    expect(lesson.logged()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('adding --greeting=Hello');
    expect(lesson.doneWhen()).toContain('the file beside the jar, not the prod one');
    expect(lesson.solutionCode()).toEqual([
      recording.greetingLog,
      recording.jarFiles['application-prod.properties'].trim(),
      recording.outsideFiles['application.properties'].trim(),
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(outside);
    expect(progress.isDone('which-setting-wins')).toBe(false);

    await lesson.run();

    expect(progress.isDone('which-setting-wins')).toBe(true);
  });
});
