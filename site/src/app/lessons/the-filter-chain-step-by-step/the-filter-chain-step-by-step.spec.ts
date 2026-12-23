import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { TheFilterChainStepByStep } from './the-filter-chain-step-by-step';

async function render() {
  const fixture = TestBed.createComponent(TheFilterChainStepByStep);
  fixture.componentRef.setInput('slug', 'the-filter-chain-step-by-step');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    request: () => host.querySelector<HTMLInputElement>('input[name="request"]:checked')?.value,
    choose: (request: string) => click(`input[name="request"][value="${request}"]`),
    predict: (status: number) => click(`input[name="prediction"][value="${status}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    names: () => all('.chain li code'),
    in: (state: string) => all(`.chain li[data-state="${state}"] code`),
    method: () => clean(host.querySelector('.method')),
    answer: () => clean(host.querySelector('.status-line')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const { filters } = recording;
const upTo = (name: string) => filters.slice(0, filters.indexOf(name));

describe('The filter chain, step by step', () => {
  afterEach(() => localStorage.clear());

  it('lists the recorded chain, untouched, before the run', async () => {
    const lesson = await render();

    expect(lesson.request()).toBe('wrongPassword');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.names()).toEqual(filters);
    expect(lesson.in('unknown')).toEqual(filters);
    expect(lesson.method()).toBe('Your method: ?');
    expect(lesson.answer()).toBe('Answer: ?');
    expect(lesson.result()).toBe('');
  });

  it('stops a wrong password at the filter that reads it', async () => {
    const lesson = await render();
    await lesson.predict(200);
    await lesson.run();

    expect(lesson.verdict()).toBe('You said 200. It is 401.');
    expect(lesson.in('passed')).toEqual(upTo('BasicAuthenticationFilter'));
    expect(lesson.in('stopped')).toEqual(['BasicAuthenticationFilter']);
    expect(lesson.in('not-reached')).toEqual(
      filters.slice(filters.indexOf('BasicAuthenticationFilter') + 1),
    );
    expect(lesson.method()).toBe('Your method: not called');
  });

  it.each(['noPassword', 'rightPassword'] as const)('lets %s through', async (request) => {
    const lesson = await render();
    await lesson.choose(request);
    await lesson.predict(200);
    await lesson.run();

    expect(lesson.verdict()).toBe('Right: it is 200.');
    expect(lesson.in('passed')).toEqual(filters);
    expect(lesson.method()).toBe('Your method: ran');
  });

  it('stops a closed address at the rules, the last filter', async () => {
    const lesson = await render();
    await lesson.choose('closed');
    await lesson.predict(401);
    await lesson.run();

    expect(lesson.verdict()).toBe('Right: it is 401.');
    expect(lesson.in('stopped')).toEqual(['AuthorizationFilter']);
    expect(lesson.answer()).toBe('Answer: 401');
  });

  it('asks again when the request changes', async () => {
    const lesson = await render();
    await lesson.predict(401);
    await lesson.run();
    await lesson.choose('closed');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.in('unknown')).toEqual(filters);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.doneWhen()).toContain('/api/orders');
    expect(lesson.solutionCode()).toEqual([recording.twoChains, recording.account]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(401);
    expect(progress.isDone('the-filter-chain-step-by-step')).toBe(false);

    await lesson.run();

    expect(progress.isDone('the-filter-chain-step-by-step')).toBe(true);
  });
});
