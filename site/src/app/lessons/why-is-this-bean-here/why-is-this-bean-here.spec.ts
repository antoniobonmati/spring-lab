import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhyIsThisBeanHere } from './why-is-this-bean-here';

async function render() {
  const fixture = TestBed.createComponent(WhyIsThisBeanHere);
  fixture.componentRef.setInput('slug', 'why-is-this-bean-here');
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
    yours: () => host.querySelector<HTMLInputElement>('input[name="yours"]:checked')?.value,
    choose: (yours: string) => click(`input[name="yours"][value="${yours}"]`),
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    sources: () => all('.source'),
    states: () =>
      [...host.querySelectorAll('.check')].map((check) => check.getAttribute('data-state')),
    messages: () => all('.check .said'),
    made: () => [...all('.templates'), ...all('.managers')],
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
    solutionMarks: () => all('app-build-it mark'),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const template = 'org.springframework.boot.jdbc.autoconfigure.JdbcTemplateAutoConfiguration';

// What the recording holds for each set of beans, written out.
const cases = [
  {
    yours: 'none',
    beans: 1,
    wrong: 0,
    sources: ["dataSourceSpring Boot's"],
    states: ['ok', 'ok', 'ok'],
    made: ['1', '1'],
    why: 'You declared no DataSource',
    code: recording.app,
    marks: [template],
  },
  {
    yours: 'two',
    beans: 0,
    wrong: 2,
    sources: ['ordersyours', 'reportsyours'],
    states: ['ok', 'failed', 'skipped'],
    made: ['0', '0'],
    why: 'Spring Boot will not choose for you',
    code: recording.two,
    marks: [template],
  },
  {
    yours: 'primary',
    beans: 1,
    wrong: 2,
    sources: ['ordersyoursprimary', 'reportsyours'],
    states: ['ok', 'ok', 'ok'],
    made: ['1', '1'],
    why: '@Primary gives the condition its one candidate',
    code: recording.primary,
    marks: ['@Primary', template],
  },
] as const;

describe('Why is this bean here?', () => {
  afterEach(() => localStorage.clear());

  it('starts with two DataSources of yours and knows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.yours()).toBe('two');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.states()).toEqual(['unknown', 'unknown', 'unknown']);
    expect(lesson.messages()).toEqual([]);
    expect(lesson.made()).toEqual(['?', '?']);
    expect(lesson.result()).toBe('');
  });

  it.each(cases)('replays the startup with $yours', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.yours);
    await lesson.predict(recorded.beans);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.beans}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.sources()).toEqual(recorded.sources);
    expect(lesson.states()).toEqual(recorded.states);
    for (const check of recording.runs[recorded.yours].checks) {
      expect(lesson.messages().join(' ')).toContain(check.message);
    }
    expect(lesson.made()).toEqual(recorded.made);
    expect(lesson.code()).toEqual([recorded.code, recording.imports.join('\n')]);
    expect(lesson.marked()).toEqual(recorded.marks);
  });

  it.each(cases)('corrects a wrong prediction for $yours', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.yours);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    const there = recorded.beans === 1 ? 'is' : 'are';
    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. There ${there} ${recorded.beans}.`);
  });

  it('asks for a new prediction when your beans change', async () => {
    const lesson = await render();
    await lesson.predict(0);
    await lesson.run();

    await lesson.choose('primary');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.states()).toEqual(['unknown', 'unknown', 'unknown']);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: make it start by adding one annotation');
    expect(lesson.doneWhen()).toContain('could not be found');
    expect(lesson.doneWhen()).toContain('ORDERS');
    expect(lesson.solutionCode()).toEqual([recording.primary, recording.controller]);
    expect(lesson.solutionMarks()).toEqual(['@Primary']);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(2);
    expect(progress.isDone('why-is-this-bean-here')).toBe(false);

    await lesson.run();

    expect(progress.isDone('why-is-this-bean-here')).toBe(true);
  });
});
