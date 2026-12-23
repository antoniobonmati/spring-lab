import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { PutItInAContainer } from './put-it-in-a-container';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(PutItInAContainer);
  fixture.componentRef.setInput('slug', 'put-it-in-a-container');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    settings: () => host.querySelectorAll('app-setting').length,
    container: () => clean(host.querySelector('.box h3')),
    heap: () => clean(host.querySelector('.box .legend')),
    filled: () => host.querySelector<HTMLElement>('.box .heap')?.style.width,
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () => host.querySelector('app-code-behind pre code')?.textContent,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

describe('Put it in a container', () => {
  afterEach(() => localStorage.clear());

  it('shows the container without its heap before the run', async () => {
    const lesson = await render();

    expect(lesson.container()).toBe('A container with 512 MB');
    expect(lesson.heap()).toBe('Heap may grow to ?');
    expect(lesson.filled()).toBe('0%');
    expect(lesson.code()).toBe(recording.plain);
    expect(lesson.settings()).toBe(0);
    expect(lesson.answer()).toBe('');
  });

  it('replays the quarter that Java takes', async () => {
    const lesson = await render();
    await lesson.predict('512 MB');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said “512 MB”. The heap may grow to 128 MB.');
    expect(lesson.heap()).toBe('Heap may grow to 128 MB');
    expect(lesson.filled()).toBe('25%');
  });

  it.each([
    { line: 'plain', memory: '2048', heap: '512 MB', filled: '25%' },
    { line: 'percentage', memory: '512', heap: '384 MB', filled: '75%' },
    { line: 'percentage', memory: '2048', heap: '1536 MB', filled: '75%' },
  ])('replays $line with $memory MB', async ({ line, memory, heap, filled }) => {
    const lesson = await render();
    await lesson.predict('128 MB');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: 128 MB.');

    await lesson.choose('line', line);
    await lesson.choose('memory', memory);

    expect(lesson.heap()).toBe(`Heap may grow to ${heap}`);
    expect(lesson.filled()).toBe(filled);
    expect(lesson.code()).toBe(line === 'plain' ? recording.plain : recording.percentage);
  });

  it('ends with a solution made of the recorded Dockerfile', async () => {
    const lesson = await render();

    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('128 MB');
    expect(TestBed.inject(Progress).isDone('put-it-in-a-container')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('put-it-in-a-container')).toBe(true);
  });
});
