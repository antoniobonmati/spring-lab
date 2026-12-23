import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { WhereDoesItBegin } from './where-does-it-begin';

async function render() {
  const fixture = TestBed.createComponent(WhereDoesItBegin);
  fixture.componentRef.setInput('slug', 'where-does-it-begin');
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
    calls: () => [...host.querySelectorAll('.call')].map(clean),
    inTransaction: () => [...host.querySelectorAll('.transaction .call')].map(clean),
    rows: () => [...host.querySelectorAll('.rows li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const variants = [
  {
    variant: 'directly',
    code: [recording.directly],
    inside: ['Directly.signUp', 'Billing.invoice'],
    rows: [],
    guess: 'At signUp',
    says: 'through the proxy',
  },
  {
    variant: 'sameClass',
    code: [recording.sameClass],
    inside: [],
    rows: ['Ana'],
    guess: 'Nowhere',
    says: 'never passes the proxy',
  },
  {
    variant: 'annotated',
    code: [recording.annotated],
    inside: ['CallerAnnotatedToo.signUp', 'CallerAnnotatedToo.enrol', 'Billing.invoice'],
    rows: [],
    guess: 'At signUp',
    says: 'already open',
  },
  {
    variant: 'otherBean',
    code: [recording.otherBean, recording.enroller],
    inside: ['Enroller.enrol', 'Billing.invoice'],
    rows: [],
    guess: 'At enrol',
    says: 'another bean',
  },
] as const;

describe('Where does it begin?', () => {
  afterEach(() => localStorage.clear());

  it('shows only the first call, and asks for a prediction', async () => {
    const lesson = await render();

    expect(lesson.calls()).toEqual(['SignUpController.signUp', '?']);
    expect(lesson.inTransaction()).toEqual([]);
    expect(lesson.rows()).toEqual([]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the path of the call: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual(recorded.code);

    await lesson.predict(recorded.guess);
    await lesson.run();

    expect(lesson.calls()).toEqual(
      recording.runs[recorded.variant].path.filter((call) => call !== 'proxy'),
    );
    expect(lesson.inTransaction()).toEqual(recorded.inside);
    expect(lesson.rows()).toEqual(recorded.rows);
    expect(lesson.verdict()).toContain('Right:');
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('says where it began when the prediction was wrong, and asks again', async () => {
    const lesson = await render();
    await lesson.choose('sameClass');

    await lesson.predict('At enrol');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “At enrol”. No transaction began.');

    await lesson.choose('directly');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.calls()).toEqual(['SignUpController.signUp', '?']);
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.migration,
      recording.importService,
      recording.importController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('Nowhere');
    expect(TestBed.inject(Progress).isDone('where-does-it-begin')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('where-does-it-begin')).toBe(true);
  });
});
