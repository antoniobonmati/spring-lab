import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { CallAnotherApi } from './call-another-api';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(CallAnotherApi);
  fixture.componentRef.setInput('slug', 'call-another-api');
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
    relay: () => [...host.querySelectorAll('.relay > li')].map(clean),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const variants = [
  {
    variant: 'plain',
    code: [recording.plain],
    status: 500,
    threw: 'HttpClientErrorException.NotFound',
    says: 'it is an exception',
  },
  {
    variant: 'declared',
    code: [recording.client, recording.declared],
    status: 500,
    threw: 'HttpClientErrorException.NotFound',
    says: 'thrown just the same',
  },
  {
    variant: 'translated',
    code: [recording.translated],
    status: 404,
    threw: 'ResponseStatusException',
    says: 'means to you',
  },
] as const;

describe('Call another API', () => {
  afterEach(() => localStorage.clear());

  it('shows the warehouse’s 404 and asks what the shop answers', async () => {
    const lesson = await render();

    expect(lesson.relay()).toEqual([
      'Customer',
      'GET /products/9 answers ?',
      'Your shop',
      'GET /stock/9 answers 404',
      'Warehouse',
    ]);
    expect(lesson.code()).toEqual([recording.plain]);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the call: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.code()).toEqual(recorded.code);

    await lesson.predict(recorded.status);
    await lesson.run();

    expect(lesson.relay()[1]).toBe(`GET /products/9 answers ${recorded.status}`);
    expect(lesson.relay()[2]).toBe(`Your shop threw ${recorded.threw}`);
    expect(lesson.verdict()).toBe(`Right: the shop answers ${recorded.status}.`);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another way', async () => {
    const lesson = await render();
    await lesson.predict(404);
    await lesson.run();
    expect(lesson.verdict()).toBe('You said 404. The shop answers 500.');

    await lesson.choose('translated');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.properties,
      recording.priceController,
      recording.bookController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(500);
    expect(TestBed.inject(Progress).isDone('call-another-api')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('call-another-api')).toBe(true);
  });
});
