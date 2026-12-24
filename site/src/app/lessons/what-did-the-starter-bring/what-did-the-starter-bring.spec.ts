import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhatDidTheStarterBring } from './what-did-the-starter-bring';

const slug = 'what-did-the-starter-bring';
const libraries = recording.shelves.flatMap((shelf) => shelf.libraries);

async function render() {
  const fixture = TestBed.createComponent(WhatDidTheStarterBring);
  fixture.componentRef.setInput('slug', slug);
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
    all,
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    count: () => clean(host.querySelector('.count output')),
    chips: () => all('.shelf li'),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    result: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () =>
      [...host.querySelectorAll('[aria-labelledby="code-title"] app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
    buildIt: () => clean(host.querySelector('app-build-it')),
    text: () => clean(host),
  };
}

describe('What did the starter bring?', () => {
  afterEach(() => localStorage.clear());

  it('shows the one dependency, and no library, before the run', async () => {
    const lesson = await render();

    expect(lesson.all('.stage app-code-sample code')).toHaveLength(1);
    expect(lesson.count()).toBe('?');
    expect(lesson.chips()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('unpacks every recorded library, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('More than 30');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(libraries).toHaveLength(recording.total);
    expect(lesson.count()).toBe(String(recording.total));
    expect(lesson.chips()).toEqual(libraries);
    expect(lesson.verdict()).toBe(`Right: more than 30. It is ${recording.total}.`);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['Just 1', 'About 10'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said “${guess}”. It is ${recording.total}.`);
  });

  it('shows the parent and dependency blocks, and what the starter asks for', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.parent, recording.dependency]);
    expect(lesson.all('.asks li')).toEqual(recording.asks);
    expect(lesson.text()).toContain('./mvnw dependency:tree');
  });

  it('ends with a task to build, solved by the recorded code', async () => {
    const lesson = await render();

    expect(lesson.buildIt()).toContain('localhost:8080/book');
    expect(lesson.buildIt()).toContain(recording.book);
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });

  it('gives the answer that the recorded run bears out', () => {
    expect(recording.total).toBeGreaterThan(30);
  });
});
