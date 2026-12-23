import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhoOwnsTheRelation } from './who-owns-the-relation';

async function render() {
  const fixture = TestBed.createComponent(WhoOwnsTheRelation);
  fixture.componentRef.setInput('slug', 'who-owns-the-relation');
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
    code: () => host.querySelector('[setup] code')?.textContent,
    rows: () =>
      [...host.querySelectorAll<HTMLTableRowElement>('.replay tbody tr')].map((row) =>
        [...row.cells].map(clean).join(' | '),
      ),
    counts: () => [...host.querySelectorAll('.counts dd')].map(clean),
    statements: () => [...host.querySelectorAll('.statements code')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const before = ['Coffee | 1', 'Filters | 1', 'Mug | 1'];

const variants = [
  {
    variant: 'list',
    code: recording.addToList,
    row: 'Grinder | null',
    next: '3 lines',
    says: 'only a view',
  },
  {
    variant: 'owner',
    code: recording.setOrder,
    row: 'Grinder | 1',
    next: '4 lines',
    says: 'the side Hibernate reads',
  },
  {
    variant: 'both',
    code: recording.addBoth,
    row: 'Grinder | 1',
    next: '4 lines',
    says: 'both sides',
  },
] as const;

describe('Who owns the relation?', () => {
  afterEach(() => localStorage.clear());

  it('shows the three lines that exist, and asks for a prediction', async () => {
    const lesson = await render();

    expect(lesson.rows()).toEqual(before);
    expect(lesson.counts()).toEqual(['?', '?']);
    expect(lesson.statements()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays where the new line ends up: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict('Not saved');
    await lesson.run();

    expect(lesson.rows()).toEqual([...before, recorded.row]);
    expect(lesson.counts()).toEqual(['4 lines', recorded.next]);
    expect(lesson.statements()).toEqual(recording.runs[recorded.variant].statements);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('says whether the prediction was right, and asks again for other code', async () => {
    const lesson = await render();

    await lesson.predict('With its order');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “With its order”. The Grinder is saved with no order.');

    await lesson.choose('owner');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.rows()).toEqual(before);
    await lesson.predict('With its order');
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: the Grinder is saved with its order.');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.migration,
      recording.book,
      recording.review,
      recording.reviewService,
      recording.reviewController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('With no order');
    expect(TestBed.inject(Progress).isDone('who-owns-the-relation')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('who-owns-the-relation')).toBe(true);
  });
});
