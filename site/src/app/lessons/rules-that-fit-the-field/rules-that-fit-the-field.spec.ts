import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { RulesThatFitTheField } from './rules-that-fit-the-field';
import recording from './recording.json';

const slug = 'rules-that-fit-the-field';

async function render() {
  const fixture = TestBed.createComponent(RulesThatFitTheField);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    record: (version: string) => click(`input[name="record"][value="${version}"]`),
    send: (name: string) => click(`input[name="body"][value="${name}"]`),
    body: () => host.querySelector('.request code')?.textContent,
    // Not collapsed: the spaces inside a value are what it is about.
    values: () => [...host.querySelectorAll('.fields .value')].map((value) => value.textContent),
    rules: () => all('.fields .rules'),
    verdicts: () => all('.fields output'),
    status: () => clean(host.querySelector('.reply output')),
    reply: () => clean(host.querySelector('.reply')),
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

const [nothing] = recording.exchanges;

describe('Rules that fit the field', () => {
  afterEach(() => localStorage.clear());

  it('shows the empty body and the rules, and no verdict before the run', async () => {
    const lesson = await render();

    expect(lesson.body()).toBe(nothing.body);
    expect(lesson.values()).toEqual(['nothing', 'nothing', 'nothing']);
    expect(lesson.rules()).toEqual(['@Size(min = 2, max = 30)', '@Email', '@Min(16)']);
    expect(lesson.verdicts()).toEqual(['?', '?', '?']);
    expect(lesson.status()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('passes every rule on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict(0);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: none.');
    expect(lesson.verdicts()).toEqual(['passes', 'passes', 'passes']);
    expect(lesson.status()).toBe('200');
    expect(lesson.reply()).toContain('Welcome, null!');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each([3, 1])('corrects the guess %s', async (guess) => {
    const lesson = await render();
    await lesson.predict(guess);
    await lesson.run();

    expect(lesson.verdict()).toBe('Not quite: it breaks none.');
  });

  it('then shows every recorded body against both records', async () => {
    const lesson = await render();
    await lesson.predict(0);
    await lesson.run();

    for (const exchange of recording.exchanges) {
      await lesson.record(exchange.required ? 'required' : 'optional');
      await lesson.send(exchange.name);

      expect(lesson.body()).toBe(exchange.body);
      expect(lesson.status()).toBe(String(exchange.status));
      expect(lesson.verdicts()).toEqual(
        ['name', 'email', 'age'].map(
          (field) => exchange.broken.find((broken) => broken.field === field)?.message ?? 'passes',
        ),
      );
      expect(lesson.code()).toContain(exchange.required ? recording.required : recording.optional);
    }
  });

  it('shows the values of a body, quotes around text', async () => {
    const lesson = await render();
    await lesson.predict(0);
    await lesson.run();
    await lesson.send('blanks');

    expect(lesson.values()).toEqual(['"  "', '""', '16']);
    await lesson.record('required');
    expect(lesson.rules()).toEqual([
      '@NotBlank @Size(min = 2, max = 30)',
      '@NotBlank @Email',
      '@NotNull @Min(16)',
    ]);
  });

  it('shows the recorded code and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.optional, recording.controller]);
    expect(lesson.solutionCode()).toEqual([recording.solutionBook, recording.solution]);
  });
});
