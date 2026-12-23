import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ChangeItWithoutBreakingIt } from './change-it-without-breaking-it';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(ChangeItWithoutBreakingIt);
  fixture.componentRef.setInput('slug', 'change-it-without-breaking-it');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (variant: string) => click(`input[name="variant"][value="${variant}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () => [...host.querySelectorAll('[setup] code')].map((code) => code.textContent),
    phones: () =>
      [...host.querySelectorAll('.phone')].map((phone) =>
        [...phone.querySelectorAll('h3, .sends, .screen li, .screen p')].map(clean),
      ),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const newApp = ['New app', 'Sends API-Version: 2, shows title', 'Mug 10', 'Teapot 25'];
const oldHead = ['Old app', 'Sends no version, shows name'];

const variants = [
  {
    variant: 'renamed',
    code: [recording.renamed],
    guess: 'Empty names',
    old: [...oldHead, 'no name 10', 'no name 25'],
    says: '200',
  },
  {
    variant: 'versioned',
    code: [recording.versioned, 'spring.mvc.apiversion.use.header=API-Version'],
    guess: 'An error',
    old: [...oldHead, 'Error 400'],
    says: 'every request must say one',
  },
  {
    variant: 'defaulted',
    code: [recording.versioned, recording.properties],
    guess: 'The names',
    old: [...oldHead, 'Mug 10', 'Teapot 25'],
    says: 'taken as version 1',
  },
] as const;

describe('Change it without breaking it', () => {
  afterEach(() => localStorage.clear());

  it('shows both apps before the release, and asks about the old one', async () => {
    const lesson = await render();

    expect(lesson.phones()).toEqual([
      [...oldHead, '?'],
      ['New app', 'Sends API-Version: 2, shows title', '?'],
    ]);
    expect(lesson.code()).toEqual([recording.renamed]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays what both apps show: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual(recorded.code);

    await lesson.predict(recorded.guess);
    await lesson.run();

    expect(lesson.phones()).toEqual([recorded.old, newApp]);
    expect(lesson.verdict()).toBe(
      `Right: the old app shows ${recorded.guess === 'An error' ? 'an error' : recorded.guess.toLowerCase()}.`,
    );
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another release', async () => {
    const lesson = await render();
    await lesson.predict('The names');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “The names”. The old app shows empty names.');

    await lesson.choose('versioned');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.properties, recording.bookController]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('An error');
    expect(TestBed.inject(Progress).isDone('change-it-without-breaking-it')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('change-it-without-breaking-it')).toBe(true);
  });
});
