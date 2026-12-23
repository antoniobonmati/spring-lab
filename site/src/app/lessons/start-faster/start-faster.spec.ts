import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { StartFaster } from './start-faster';

async function render() {
  const fixture = TestBed.createComponent(StartFaster);
  fixture.componentRef.setInput('slug', 'start-faster');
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
    way: () => host.querySelector<HTMLInputElement>('input[name="way"]:checked')?.value,
    choose: (way: string) => click(`input[name="way"][value="${way}"]`),
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    beans: () => all('.beans li'),
    facts: () => all('.facts div'),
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

const facts = (all: number, reads: string, cached: string, missing: string, reports: number) => [
  `Beans in the whole context at start ${all}`,
  `Reads configuration classes at start ${reads}`,
  `Spring’s classes come from an AOT cache ${cached}`,
  `Without mail.host ${missing}`,
  `With app.reports=true, GET /reports answers ${reports}`,
];

const built = ['orderController built', 'orders built', 'mail built'];
const { plain, lazy, aot, cache } = recording.ways;
const training = recording.training.join(' ');

// What the recording holds for each way to start, written out.
const ways = [
  {
    way: 'aot',
    count: 3,
    wrong: 0,
    beans: built,
    facts: facts(aot.allAtStart, 'no', 'no', 'does not start', 404),
    why: 'The beans themselves are still made at startup',
    how: [recording.plugin, '-Dspring.aot.enabled=true'],
  },
  {
    way: 'cache',
    count: 3,
    wrong: 1,
    beans: built,
    facts: facts(cache.allAtStart, 'yes', 'yes', 'does not start', 200),
    why: 'Spring does exactly the same work',
    how: [`${training}\n-XX:AOTCache=app.aot`],
  },
  {
    way: 'lazy',
    count: 0,
    wrong: 3,
    beans: ['orderController not yet', 'orders not yet', 'mail not yet'],
    facts: facts(lazy.allAtStart, 'yes', 'no', 'starts; GET /orders answers 500', 200),
    why: 'the only one of these that builds less',
    how: ['spring.main.lazy-initialization=true'],
  },
  {
    way: 'plain',
    count: 3,
    wrong: 1,
    beans: built,
    facts: facts(plain.allAtStart, 'yes', 'no', 'does not start', 200),
    why: 'stops the start',
    how: [],
  },
] as const;

describe('Start faster', () => {
  afterEach(() => localStorage.clear());

  it('starts on Spring AOT and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('aot');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.beans()).toEqual(['orderController ?', 'orders ?', 'mail ?']);
    expect(lesson.facts().every((fact) => fact.endsWith('?'))).toBe(true);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays a start with $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.count);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.count}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.beans()).toEqual(recorded.beans);
    expect(lesson.facts()).toEqual(recorded.facts);
    expect(lesson.code()).toEqual([...recorded.how, recording.mail, recording.reports]);
  });

  it.each(ways)('corrects a wrong prediction for $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.count}.`);
  });

  it('asks for a new prediction when the way changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    await lesson.choose('lazy');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.beans()).toEqual(['orderController ?', 'orders ?', 'mail ?']);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('spring.main.lazy-initialization=true');
    expect(lesson.doneWhen()).toContain('does not start');
    expect(lesson.solutionCode()).toEqual([
      recording.buildProperties,
      recording.buildApp,
      recording.buildMail,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('start-faster')).toBe(false);

    await lesson.run();

    expect(progress.isDone('start-faster')).toBe(true);
  });
});
