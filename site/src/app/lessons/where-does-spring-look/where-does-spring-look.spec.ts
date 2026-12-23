import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { WhereDoesSpringLook } from './where-does-spring-look';
import recording from './recording.json';

const slug = 'where-does-spring-look';

async function render() {
  const fixture = TestBed.createComponent(WhereDoesSpringLook);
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
    move: (place: string) => click(`input[name="place"][value="${place}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    files: () => all('.folders li'),
    searched: () => all('.folders .searched li'),
    state: () => clean(host.querySelector('.status')),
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

const names = (files: readonly string[]) => files.map((file) => file.split('/').at(-1));

describe('Where does Spring look?', () => {
  afterEach(() => localStorage.clear());

  it('starts with Greeter next door and tells nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.files()).toEqual(names(recording.beside.files));
    expect(lesson.searched()).toEqual([]);
    expect(lesson.state()).toBe('Not started yet');
    expect(lesson.result()).toBe('');
  });

  it('does not start with Greeter next door, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('It does not start');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: it does not start.');
    expect(lesson.state()).toContain(recording.beside.problem.description);
    expect(lesson.searched()).not.toContain('Greeter.java');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['same', 'inside'] as const)('starts with Greeter in the %s folder', async (place) => {
    const lesson = await render();
    await lesson.move(place);
    await lesson.predict('It does not start');
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it starts and answers.');
    expect(lesson.state()).toContain(recording[place].answer);
    expect(lesson.searched()).toContain('Greeter.java');
  });

  it('asks for a new prediction when Greeter moves', async () => {
    const lesson = await render();
    await lesson.predict('It does not start');
    await lesson.run();

    await lesson.move('same');

    expect(lesson.result()).toBe('');
    expect(lesson.state()).toBe('Not started yet');
  });

  it('shows the recorded files of the chosen place, and the recorded solution', async () => {
    const lesson = await render();
    expect(lesson.code()).toEqual([recording.beside.application, recording.beside.greeter]);

    await lesson.move('inside');

    expect(lesson.code()).toEqual([recording.inside.application, recording.inside.greeter]);
    expect(lesson.solutionCode()).toEqual([recording.solutionGreeter, recording.solutionGuestList]);
  });
});
