import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { TwoPeopleEditTheSameRow } from './two-people-edit-the-same-row';

async function render() {
  const fixture = TestBed.createComponent(TwoPeopleEditTheSameRow);
  fixture.componentRef.setInput('slug', 'two-people-edit-the-same-row');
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
    code: () => host.querySelector('[setup] code')?.textContent,
    people: () =>
      [...host.querySelectorAll('.person')].map((person) =>
        [...person.querySelectorAll('h3, p')].map(clean),
      ),
    row: () => [...host.querySelectorAll('.replay tbody td')].map(clean),
    updates: () => [...host.querySelectorAll('.updates code')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const variants = [
  {
    variant: 'unversioned',
    code: recording.unversioned,
    version: '',
    ben: '200 OK',
    row: ['Big mug', '10', '0'],
    says: 'writes every field',
  },
  {
    variant: 'ignored',
    code: recording.versioned,
    version: ', version 0',
    ben: '200 OK',
    row: ['Big mug', '10', '2'],
    says: 'as it is now',
  },
  {
    variant: 'carried',
    code: recording.carried,
    version: ', version 0',
    ben: '409 Conflict',
    row: ['Mug', '12', '1'],
    says: 'refuses to save',
  },
] as const;

describe('Two people edit the same row', () => {
  afterEach(() => localStorage.clear());

  it('shows what both opened, and asks for a prediction', async () => {
    const lesson = await render();

    expect(lesson.people()).toEqual([
      ['Ana', 'Opens: Mug, 10', 'Saves: Mug, 12', 'Gets: ?'],
      ['Ben', 'Opens: Mug, 10', 'Then saves: Big mug, 10', 'Gets: ?'],
    ]);
    expect(lesson.row()).toEqual(['Mug', '10', '0']);
    expect(lesson.updates()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the two saves: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toBe(recorded.code);

    await lesson.predict(12);
    await lesson.run();

    const version = recorded.version;
    expect(lesson.people()).toEqual([
      ['Ana', `Opens: Mug, 10${version}`, `Saves: Mug, 12${version}`, 'Gets: 200 OK'],
      [
        'Ben',
        `Opens: Mug, 10${version}`,
        `Then saves: Big mug, 10${version}`,
        `Gets: ${recorded.ben}`,
      ],
    ]);
    expect(lesson.row()).toEqual(recorded.row);
    const { ana, ben } = recording.runs[recorded.variant];
    expect(lesson.updates()).toEqual([...ana.updates, ...ben.updates]);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('says whether the prediction was right, and asks again for another application', async () => {
    const lesson = await render();

    await lesson.predict(12);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 12. The price is 10.');

    await lesson.choose('carried');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.row()).toEqual(['Mug', '10', '0']);
    await lesson.predict(12);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: the price is 12.');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.migration,
      recording.book,
      recording.bookController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(10);
    expect(TestBed.inject(Progress).isDone('two-people-edit-the-same-row')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('two-people-edit-the-same-row')).toBe(true);
  });
});
