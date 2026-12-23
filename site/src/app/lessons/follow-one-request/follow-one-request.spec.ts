import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { FollowOneRequest } from './follow-one-request';

async function render() {
  const fixture = TestBed.createComponent(FollowOneRequest);
  fixture.componentRef.setInput('slug', 'follow-one-request');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    client: () => host.querySelector<HTMLInputElement>('input[name="client"]:checked')?.value,
    choose: (client: string) => click(`input[name="client"][value="${client}"]`),
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    traces: () =>
      [...host.querySelectorAll('.trace')].map((trace) => [
        clean(trace.querySelector('h3')),
        ...[...trace.querySelectorAll('li')].map(clean),
      ]),
    header: () => clean(host.querySelector('.header')),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const offer = 'shop server http get /offer';

// What the recording holds for each way to call, written out.
const ways = [
  {
    client: 'create',
    traces: 2,
    wrong: 1,
    trees: [
      ['trace A', offer],
      ['trace B', 'stock server http get /stock'],
    ],
    header: 'The stock service was told of: no trace',
    why: 'sent no traceparent header',
  },
  {
    client: 'thread',
    traces: 2,
    wrong: 1,
    trees: [
      ['trace A', offer],
      ['trace B', 'shop client http get', 'stock server http get /stock'],
    ],
    header: 'The stock service was told of: trace B',
    why: 'lives with the thread',
  },
  {
    client: 'builder',
    traces: 1,
    wrong: 2,
    trees: [['trace A', offer, 'shop client http get', 'stock server http get /stock']],
    header: 'The stock service was told of: trace A',
    why: 'observation already set up',
  },
] as const;

describe('Follow one request', () => {
  afterEach(() => localStorage.clear());

  it('starts on RestClient.create and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.client()).toBe('create');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.traces()).toEqual([]);
    expect(lesson.header()).toBe('The stock service was told of: ?');
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays a call with $client', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.client);
    await lesson.predict(recorded.traces);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.traces}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.traces()).toEqual(recorded.trees);
    expect(lesson.header()).toBe(recorded.header);
    expect(lesson.code()).toEqual([recording[recorded.client], recording.controller]);
  });

  it.each(ways)('corrects a wrong prediction for $client', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.client);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.traces}.`);
  });

  it('asks for a new prediction when the client changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    await lesson.choose('builder');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.traces()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('from another thread');
    expect(lesson.doneWhen()).toContain('same trace id');
    expect(lesson.solutionCode()).toEqual([
      recording.carry,
      recording.interface,
      recording.thread,
      recording.controller,
      recording.stock,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('follow-one-request')).toBe(false);

    await lesson.run();

    expect(progress.isDone('follow-one-request')).toBe(true);
  });
});
