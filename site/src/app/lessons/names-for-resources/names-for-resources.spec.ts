import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { NamesForResources } from './names-for-resources';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(NamesForResources);
  fixture.componentRef.setInput('slug', 'names-for-resources');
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
    requests: () =>
      [...host.querySelectorAll('.requests li')].map((request) =>
        [...request.querySelectorAll('.line, .status-line, .fate')].map(clean),
      ),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

describe('Names for resources', () => {
  afterEach(() => localStorage.clear());

  it('shows the four requests before anything is sent', async () => {
    const lesson = await render();

    expect(lesson.requests()).toEqual(
      ['GET', 'POST', 'PUT', 'DELETE'].map((method) => [
        `${method} /deleteOrder?id=7`,
        'Answer: ?',
        'Order 7: ?',
      ]),
    );
    expect(lesson.code()).toBe(recording.verbs);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('replays the verb in the address: every method deletes', async () => {
    const lesson = await render();

    await lesson.predict(1);
    await lesson.run();

    expect(lesson.requests()).toEqual(
      ['GET', 'POST', 'PUT', 'DELETE'].map((method) => [
        `${method} /deleteOrder?id=7`,
        'Answer: 200',
        'Order 7: deleted',
      ]),
    );
    expect(lesson.verdict()).toBe('You said 1. 4 of the 4 requests delete it.');
    expect(lesson.answer()).toContain('takes every method');
  });

  it('replays the resource: only DELETE deletes, and the refusal says what is allowed', async () => {
    const lesson = await render();
    await lesson.choose('resources');
    expect(lesson.code()).toBe(recording.resources);

    await lesson.predict(1);
    await lesson.run();

    expect(lesson.requests()).toEqual([
      ['GET /orders/7', 'Answer: 200', 'Order 7: still there'],
      ['POST /orders/7', 'Answer: 405 Allow: DELETE, GET', 'Order 7: still there'],
      ['PUT /orders/7', 'Answer: 405 Allow: DELETE, GET', 'Order 7: still there'],
      ['DELETE /orders/7', 'Answer: 204', 'Order 7: deleted'],
    ]);
    expect(lesson.verdict()).toBe('Right: only 1 of the 4 requests deletes it.');
    expect(lesson.answer()).toContain('the method says what to do');
  });

  it('asks again for the other naming', async () => {
    const lesson = await render();
    await lesson.predict(4);
    await lesson.run();
    expect(lesson.verdict()).toBe('Right: 4 of the 4 requests delete it.');

    await lesson.choose('resources');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded code', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([recording.book]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict(2);
    expect(TestBed.inject(Progress).isDone('names-for-resources')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('names-for-resources')).toBe(true);
  });
});
