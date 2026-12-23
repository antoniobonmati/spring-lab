import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { DocumentItFromTheCode } from './document-it-from-the-code';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(DocumentItFromTheCode);
  fixture.componentRef.setInput('slug', 'document-it-from-the-code');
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
    document: () =>
      [...host.querySelectorAll('.address')].map((address) =>
        [...address.querySelectorAll('h3, li, p')].map(clean),
      ),
    real: () => clean(host.querySelector('.real')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const list = 'GET /products';
const one = 'GET /products/{id}';

const variants = [
  {
    variant: 'status',
    code: [recording.status],
    guess: 'Neither',
    document: [
      [list, '200'],
      [one, '200'],
    ],
    fact: 'neither address says it can answer 404',
    says: 'does not read what a method does',
  },
  {
    variant: 'handler',
    code: [recording.handler, recording.advice],
    guess: 'Both',
    document: [
      [list, '200', '404'],
      [one, '200', '404'],
    ],
    fact: 'both addresses say they can answer 404',
    says: 'also on the list',
  },
  {
    variant: 'annotated',
    code: [recording.annotated],
    guess: 'Only one product',
    document: [
      [list, '200'],
      [one, '200', '404'],
    ],
    fact: 'only the address of one product says it can answer 404',
    says: 'where it is true',
  },
] as const;

describe('Document it from the code', () => {
  afterEach(() => localStorage.clear());

  it('shows the addresses, and asks what the document says about them', async () => {
    const lesson = await render();

    expect(lesson.document()).toEqual([
      [list, '?'],
      [one, '?'],
    ]);
    expect(lesson.real()).toBe('');
    expect(lesson.code()).toEqual([recording.status]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the generated document: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual(recorded.code);

    await lesson.predict(recorded.guess);
    await lesson.run();

    expect(lesson.document()).toEqual(recorded.document);
    expect(lesson.real()).toBe('The real call: GET /products/99 answers 404.');
    expect(lesson.verdict()).toBe(`Right: ${recorded.fact}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for other code', async () => {
    const lesson = await render();
    await lesson.predict('Only one product');
    await lesson.run();
    expect(lesson.verdict()).toBe(
      'You said “Only one product”. Neither address says it can answer 404.',
    );

    await lesson.choose('handler');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.real()).toBe('');
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.dependency, recording.bookController]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('Both');
    expect(TestBed.inject(Progress).isDone('document-it-from-the-code')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('document-it-from-the-code')).toBe(true);
  });
});
