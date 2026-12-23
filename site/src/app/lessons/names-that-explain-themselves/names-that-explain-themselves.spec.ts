import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { NamesThatExplainThemselves } from './names-that-explain-themselves';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(NamesThatExplainThemselves);
  fixture.componentRef.setInput('slug', 'names-that-explain-themselves');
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
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () =>
      [...host.querySelectorAll('[setup] app-code-sample code')].map((code) => code.textContent),
    matches: () =>
      [...host.querySelectorAll('.matches > div')].map((match) =>
        [...match.querySelectorAll('dt, dd')].map(clean),
      ),
    reply: () => clean(host.querySelector('.reply')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const path = ['/products', 'found: @GetMapping("/products")'];
const found = ['q=mug', 'Spring looks for q: found'];
const mugs = 'Answer: 200 ["Mug","Travel mug"]';

const variants = [
  {
    variant: 'classRenamed',
    status: 200,
    matches: [
      path,
      found,
      ['ProductSearch, productsNamedLike', 'no request ever says these names'],
    ],
    reply: mugs,
    says: 'Nobody outside sees',
  },
  {
    variant: 'parameterRenamed',
    status: 400,
    matches: [
      path,
      ['q=mug', 'Spring looks for searchText: not there'],
      ['ProductController, get', 'no request ever says these names'],
    ],
    reply: `Answer: 400 ${recording.runs.parameterRenamed.error}`,
    says: 'the name of your parameter',
  },
  {
    variant: 'pinned',
    status: 200,
    matches: [path, found, ['ProductController, get', 'no request ever says these names']],
    reply: mugs,
    says: 'yours again',
  },
] as const;

describe('Names that explain themselves', () => {
  afterEach(() => localStorage.clear());

  it('shows the request before the run, and asks what it gets', async () => {
    const lesson = await render();

    expect(lesson.matches()).toEqual([
      ['/products', '?'],
      ['q=mug', '?'],
      ['ProductSearch, productsNamedLike', '?'],
    ]);
    expect(lesson.code()).toEqual([recording.before, recording.classRenamed]);
    expect(lesson.reply()).toBe('Answer: ?');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the request: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual([recording.before, recording[recorded.variant]]);

    await lesson.predict(recorded.status);
    await lesson.run();

    expect(lesson.matches()).toEqual(recorded.matches);
    expect(lesson.reply()).toBe(recorded.reply);
    expect(lesson.verdict()).toBe(`Right: the app gets ${recorded.status}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another rename', async () => {
    const lesson = await render();
    await lesson.choose('parameterRenamed');
    await lesson.predict(200);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 200. The app gets 400.');

    await lesson.choose('pinned');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.bookController]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(200);
    expect(TestBed.inject(Progress).isDone('names-that-explain-themselves')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('names-that-explain-themselves')).toBe(true);
  });
});
