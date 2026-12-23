import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { HowManyObjects } from './how-many-objects';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(HowManyObjects);
  fixture.componentRef.setInput('slug', 'how-many-objects');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const run = () => host.querySelector<HTMLButtonElement>('.run');
  return {
    solution: () => host.querySelector<HTMLDetailsElement>('app-build-it details'),
    openSolution: () => click('app-build-it summary'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
    solutionMarks: () => all('app-build-it mark'),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
    choose: (scope: string) => click(`input[name="scope"][value="${scope}"]`),
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => run()?.disabled,
    hint: () => clean(host.querySelector(`#${run()?.getAttribute('aria-describedby')}`)),
    scope: () => host.querySelector<HTMLInputElement>('input[name="scope"]:checked')?.value,
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    startup: () => clean(host.querySelector('.startup span')),
    panel: () => all('li .user:nth-of-type(1) b'),
    header: () => all('li .user:nth-of-type(2) b'),
    shown: () => all('li output'),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    result: () => clean(host.querySelector('.why[aria-live="polite"]')),
    config: () => clean(host.querySelector('app-code-behind app-code-sample code')),
    marked: () => all('app-code-behind mark'),
  };
}

const constructorLine = 'CartPanel(CartStore cart)';

// What the recording holds for each scope, written out.
const scopes = [
  {
    scope: 'singleton',
    objects: 1,
    wrong: 3,
    startup: '1 created before any request',
    panel: ['#1', '#1', '#1'],
    header: ['#1', '#1', '#1'],
    shown: ['1', '2', '3'],
    why: 'Spring created one CartStore at startup and gave it to both classes.',
    config: 'public class SingletonStore',
    marked: [constructorLine],
  },
  {
    scope: 'prototype',
    objects: 2,
    wrong: 1,
    startup: '2 created before any request',
    panel: ['#1', '#1', '#1'],
    header: ['#2', '#2', '#2'],
    shown: ['0', '0', '0'],
    why: 'only CartPanel and CartHeader ask, once each, at startup.',
    config: 'public class PrototypeStore',
    marked: ['@Scope("prototype")', constructorLine],
  },
  {
    scope: 'request',
    objects: 3,
    wrong: 2,
    startup: '0 created before any request',
    panel: ['#1', '#2', '#3'],
    header: ['#1', '#2', '#3'],
    shown: ['1', '1', '1'],
    why: 'Each request gets its own CartStore, and the panel and the header share it.',
    config: 'public class RequestStore',
    marked: ['@RequestScope', constructorLine],
  },
];

const unknown = ['?', '?', '?'];

describe('How many objects', () => {
  afterEach(() => localStorage.clear());

  it('starts on singleton and asks for a prediction before it runs', async () => {
    const lesson = await render();

    expect(lesson.scope()).toBe('singleton');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.hint()).toBe('Pick an answer first.');
    expect(lesson.result()).toBe('');
    expect(lesson.startup()).toBe('?');
    expect(lesson.panel()).toEqual(unknown);
    expect(lesson.header()).toEqual(unknown);
    expect(lesson.shown()).toEqual(unknown);

    await lesson.predict(2);

    expect(lesson.runDisabled()).toBe(false);
    expect(lesson.hint()).toBe('');
    expect(lesson.result()).toBe('');
    expect(lesson.shown()).toEqual(unknown);
  });

  it.each(scopes)('replays what Spring recorded with $scope scope', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.scope);
    await lesson.predict(recorded.objects);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.objects}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.startup()).toBe(recorded.startup);
    expect(lesson.panel()).toEqual(recorded.panel);
    expect(lesson.header()).toEqual(recorded.header);
    expect(lesson.shown()).toEqual(recorded.shown);
  });

  it.each(scopes)('corrects a wrong prediction with $scope scope', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.scope);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. Spring made ${recorded.objects}.`);
    expect(lesson.shown()).toEqual(recorded.shown);
  });

  it.each(scopes)('shows the $scope configuration and marks its lines', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.scope);

    expect(lesson.config()).toContain(recorded.config);
    expect(lesson.marked()).toEqual(recorded.marked);
  });

  it('asks for a new prediction when the scope changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    await lesson.choose('prototype');

    expect(lesson.scope()).toBe('prototype');
    expect(lesson.result()).toBe('');
    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.startup()).toBe('?');
    expect(lesson.panel()).toEqual(unknown);
    expect(lesson.header()).toEqual(unknown);
    expect(lesson.shown()).toEqual(unknown);
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 1: make both pages count together.');
    expect(lesson.task()).toContain('Step 2: add one line so each page has its own count.');
    expect(lesson.doneWhen()).toContain('/left twice and then /right once');
    expect(lesson.doneWhen()).toContain('1, 2, 3');
    expect(lesson.doneWhen()).toContain('1, 2, 1');
    expect(lesson.solution()?.open).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.visitCounter,
      recording.leftPage,
      recording.rightPage,
    ]);
    expect(lesson.solutionMarks()).toEqual(['@Scope("prototype")']);
  });

  it('does not count the lesson as done when the solution is opened', async () => {
    const lesson = await render();

    await lesson.openSolution();

    expect(lesson.solution()?.open).toBe(true);
    expect(TestBed.inject(Progress).isDone('how-many-objects')).toBe(false);
    expect(localStorage.getItem('spring-lab:done')).toBeNull();
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.choose('request');
    await lesson.predict(3);
    expect(progress.isDone('how-many-objects')).toBe(false);

    await lesson.run();

    expect(progress.isDone('how-many-objects')).toBe(true);
  });
});
