import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { OnlyTheOwnerMayEdit } from './only-the-owner-may-edit';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(OnlyTheOwnerMayEdit);
  fixture.componentRef.setInput('slug', 'only-the-owner-may-edit');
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
    code: () => [...host.querySelectorAll('[setup] code')].map((code) => code.textContent),
    timeline: () =>
      [...host.querySelectorAll('.timeline li')].map((moment) =>
        [...moment.querySelectorAll('.request, .text')].map(clean),
      ),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const start = ['Ana’s note', '“Call the dentist”'];
const anas = ['Ana sends a new text: 200', '“Call the dentist at 9”'];
const overwritten = ['Ben sends a new text: 200', '“Ben was here”'];

const variants = [
  {
    variant: 'signedIn',
    code: [recording.anyone],
    status: 200,
    ben: overwritten,
    says: 'Nothing compared him',
  },
  {
    variant: 'annotated',
    code: [recording.ownerOnly],
    status: 200,
    ben: overwritten,
    says: 'protects nothing',
  },
  {
    variant: 'enabled',
    code: [recording.ownerOnly, recording.methodSecurity],
    status: 403,
    ben: ['Ben sends a new text: 403', '“Call the dentist”'],
    says: 'does not run',
  },
] as const;

describe('Only the owner may edit', () => {
  afterEach(() => localStorage.clear());

  it('shows the note, and asks what Ben gets', async () => {
    const lesson = await render();

    expect(lesson.timeline()).toEqual([
      start,
      ['Ben sends a new text: ?', '?'],
      ['Ana sends a new text: ?', '?'],
    ]);
    expect(lesson.code()).toEqual([recording.anyone]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays both edits: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual(recorded.code);

    await lesson.predict(recorded.status);
    await lesson.run();

    expect(lesson.timeline()).toEqual([start, recorded.ben, anas]);
    expect(lesson.verdict()).toBe(`Right: Ben gets ${recorded.status}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another method', async () => {
    const lesson = await render();
    await lesson.choose('annotated');
    await lesson.predict(403);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 403. Ben gets 200.');

    await lesson.choose('enabled');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.buildDraftSecurity,
      recording.buildDrafts,
      recording.buildDraftController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(403);
    expect(TestBed.inject(Progress).isDone('only-the-owner-may-edit')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('only-the-owner-may-edit')).toBe(true);
  });
});
