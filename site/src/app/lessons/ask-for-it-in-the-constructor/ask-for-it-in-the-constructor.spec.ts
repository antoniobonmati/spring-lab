import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { AskForItInTheConstructor } from './ask-for-it-in-the-constructor';
import recording from './recording.json';

const slug = 'ask-for-it-in-the-constructor';

async function render() {
  const fixture = TestBed.createComponent(AskForItInTheConstructor);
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
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    constructors: () => all('.chain code'),
    turns: () => all('.chain output'),
    printed: () => all('.console li'),
    reply: () => clean(host.querySelector('.reply output')),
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

describe('Ask for it in the constructor', () => {
  afterEach(() => localStorage.clear());

  it('shows what each constructor asks for, and no order, before the run', async () => {
    const lesson = await render();

    expect(lesson.constructors()).toEqual([
      'HelloController(Greeter greeter)',
      'Greeter(GuestList guestList)',
      'GuestList()',
    ]);
    expect(lesson.turns()).toEqual(['?', '?', '?']);
    expect(lesson.printed()).toEqual(['?']);
    expect(lesson.reply()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('shows the recorded order and answer on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('GuestList');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: GuestList.');
    expect(lesson.turns()).toEqual(['3', '2', '1']);
    expect(lesson.printed()).toEqual(recording.printed);
    expect(lesson.reply()).toBe(recording.answer);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['HelloController', 'Greeter'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: GuestList is first.');
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.controller, recording.greeter, recording.guestList]);
    expect(lesson.solutionCode()).toEqual([recording.solution, recording.solutionController]);
  });
});
