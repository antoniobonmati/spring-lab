import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { WhereDoesTheRuleGo } from './where-does-the-rule-go';
import recording from './recording.json';

const slug = 'where-does-the-rule-go';

async function render() {
  const fixture = TestBed.createComponent(WhereDoesTheRuleGo);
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

const RIGHT = 'Emma twice, and Dune';

describe('Where does the rule go?', () => {
  afterEach(() => localStorage.clear());

  it('shows Emma, the guarded door and nothing of the import before the run', async () => {
    const lesson = await render();

    expect(lesson.all('.doors li')).toEqual(['POST /books asks: is it there?', 'POST /imports ?']);
    expect(lesson.all('tbody tr')).toEqual(['Emma']);
    expect(lesson.text('.imported')).toBe('?');
    expect(lesson.verdict()).toBe('');
  });

  it('gets Emma in twice on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: Emma is there twice.');
    expect(lesson.all('.doors li')).toEqual([
      'POST /books asks: is it there?',
      'POST /imports just saves',
    ]);
    expect(lesson.all('tbody tr')).toEqual(['Emma', 'Emma new', 'Dune new']);
    expect(lesson.text('.imported')).toBe(recording.runs[0].steps[2].body);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['Emma and Dune', 'Only Emma'])('corrects the guess “%s”', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: Emma is there twice.');
  });

  it('then keeps one Emma when the rule is in the service', async () => {
    const lesson = await render();
    await lesson.predict(RIGHT);
    await lesson.run();

    await lesson.choose('rule', 'service');
    expect(lesson.all('.doors li')).toEqual([
      'POST /books asks the service',
      'POST /imports asks the service',
    ]);
    expect(lesson.text('.guard')).toBe('BookService asks: is it there?');
    expect(lesson.all('tbody tr')).toEqual(['Emma', 'Dune new']);
    expect(lesson.text('.imported')).toBe(recording.runs[1].steps[2].body);
    expect(lesson.code()).toEqual([
      recording.service,
      recording.askingController,
      recording.askingImport,
      recording.repository,
    ]);
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([
      recording.ruleInController,
      recording.plainImport,
      recording.repository,
    ]);
    expect(lesson.solutionCode()).toEqual([
      recording.solutionRepository,
      recording.solutionService,
    ]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const { steps } = recording.runs.find(({ rule }) => rule === 'controller')!;
    expect(steps[2].titles).toEqual(['Emma', 'Emma', 'Dune']);
  });
});
