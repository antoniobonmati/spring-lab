import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { BornUsedDestroyed } from './born-used-destroyed';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(BornUsedDestroyed);
  fixture.componentRef.setInput('slug', 'born-used-destroyed');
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
    declaration: () =>
      host.querySelector<HTMLInputElement>('input[name="declaration"]:checked')?.value,
    declare: (value: string) => click(`input[name="declaration"][value="${value}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    born: () => all('.born .call'),
    used: () => all('.used .call'),
    destroyed: () => all('.destroyed .call'),
    never: () => all('.never .call'),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    config: () => host.querySelector('app-code-behind code')?.textContent,
    marked: () => all('app-code-behind mark'),
    order: () => all('app-deep-dive ol li'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionMarks: () => all('app-build-it mark'),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

// What the recording holds for each declaration, written out.
const declarations = [
  {
    declaration: 'bean',
    answer: 'close()',
    wrong: 'nothing',
    destroyed: ['close()'],
    never: ['shutdown()', 'stop()'],
    why: 'The first one it finds is the only one it calls.',
    mark: '@Bean',
  },
  {
    declaration: 'keptOpen',
    answer: 'nothing',
    wrong: 'close()',
    destroyed: ['nothing'],
    never: ['close()', 'shutdown()', 'stop()'],
    why: 'An empty destroyMethod turns the guessing off.',
    mark: '@Bean(destroyMethod = "")',
  },
  {
    declaration: 'imported',
    answer: 'nothing',
    wrong: 'close()',
    destroyed: ['nothing'],
    never: ['close()', 'shutdown()', 'stop()'],
    why: 'The same class, and nothing closes it.',
    mark: '@Import(MailClient.class)',
  },
] as const;

describe('Born, used, destroyed', () => {
  afterEach(() => localStorage.clear());

  it('starts on a @Bean method and asks for a prediction before it shows anything', async () => {
    const lesson = await render();

    expect(lesson.declaration()).toBe('bean');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.result()).toBe('');
    expect([lesson.born(), lesson.used(), lesson.destroyed(), lesson.never()]).toEqual([
      ['?'],
      ['?'],
      ['?'],
      ['?'],
    ]);
  });

  it.each(declarations)('replays the life recorded for $declaration', async (recorded) => {
    const lesson = await render();
    await lesson.declare(recorded.declaration);
    await lesson.predict(recorded.answer);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.answer}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.born()).toEqual(['constructor']);
    expect(lesson.used()).toEqual(['send()']);
    expect(lesson.destroyed()).toEqual(recorded.destroyed);
    expect(lesson.never()).toEqual(recorded.never);
  });

  it.each(declarations)('corrects a wrong prediction for $declaration', async (recorded) => {
    const lesson = await render();
    await lesson.declare(recorded.declaration);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. Spring called ${recorded.answer}.`);
  });

  it.each(declarations)('shows the recorded $declaration code and marks it', async (recorded) => {
    const lesson = await render();
    await lesson.declare(recorded.declaration);

    expect(lesson.config()).toBe(recording.runs[recorded.declaration].config);
    expect(lesson.marked()).toEqual([recorded.mark]);
  });

  it('asks for a new prediction when the declaration changes', async () => {
    const lesson = await render();
    await lesson.predict('close()');
    await lesson.run();

    await lesson.declare('imported');

    expect(lesson.result()).toBe('');
    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.destroyed()).toEqual(['?']);
  });

  it('shows the recorded order of every callback', async () => {
    const lesson = await render();

    expect(lesson.order()).toEqual([
      'constructor',
      'setBeanName()',
      '@PostConstruct',
      'afterPropertiesSet()',
      'initMethod',
      '@PreDestroy',
      'destroy()',
      'destroyMethod',
    ]);
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: change one line so Spring leaves it open.');
    expect(lesson.doneWhen()).toContain('closed');
    expect(lesson.solutionCode()).toEqual([recording.reportFile, recording.reportConfig]);
    expect(lesson.solutionMarks()).toEqual(['@Bean(destroyMethod = "")']);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('nothing');
    expect(progress.isDone('born-used-destroyed')).toBe(false);

    await lesson.run();

    expect(progress.isDone('born-used-destroyed')).toBe(true);
  });
});
