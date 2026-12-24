import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { WhatDoesTheApiShow } from './what-does-the-api-show';
import recording from './recording.json';

const slug = 'what-does-the-api-show';

async function render() {
  const fixture = TestBed.createComponent(WhatDoesTheApiShow);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const codes = (selector: string) =>
    [...host.querySelectorAll(selector)].map((code) => code.textContent);
  return {
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    all,
    text: (selector: string) => clean(host.querySelector(selector)),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    code: () => codes('[aria-labelledby="code-title"] app-code-sample code'),
    solutionCode: () => codes('app-build-it details app-code-sample code'),
  };
}

const RIGHT = 'Ana’s name too';

describe('What does the API show?', () => {
  afterEach(() => localStorage.clear());

  it('shows the new field, and not yet what a stranger gets', async () => {
    const lesson = await render();

    expect(lesson.all('.object li')).toEqual(['id 1', 'title Emma', 'lentTo Ana new']);
    expect(lesson.text('.yesterday code')).toBe(recording.runs[0].body);
    expect(lesson.all('.today li')).toEqual(['?']);
    expect(lesson.verdict()).toBe('');
  });

  it('shows the borrower on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: Ana’s name too.');
    expect(lesson.all('.today li')).toEqual(['title Emma', 'id 1', 'lentTo Ana']);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['Its title and id, as before', 'An error'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: they see Ana’s name too.');
  });

  it('then leaves the name out when the method returns a BookView', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    await lesson.run();

    await lesson.choose('returns', 'view');
    expect(lesson.all('.today li')).toEqual(['id 1', 'title Emma']);
    expect(lesson.code()).toEqual([recording.book, recording.viewController, recording.bookView]);

    await lesson.choose('returns', 'entity');
    expect(lesson.all('.today li')).toHaveLength(3);
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.book, recording.controller]);
    expect(lesson.solutionCode()).toEqual([
      recording.solutionMember,
      recording.solutionNewMember,
      recording.solutionView,
      recording.solutionController,
    ]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const { body } = recording.runs.find(({ version }) => version === 'after')!;
    expect(JSON.parse(body).lentTo).toBe(recording.borrower);
  });
});
