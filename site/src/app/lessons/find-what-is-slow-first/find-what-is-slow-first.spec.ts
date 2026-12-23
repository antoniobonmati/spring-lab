import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { FindWhatIsSlowFirst } from './find-what-is-slow-first';

async function render() {
  const fixture = TestBed.createComponent(FindWhatIsSlowFirst);
  fixture.componentRef.setInput('slug', 'find-what-is-slow-first');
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
    returns: () => host.querySelector<HTMLInputElement>('input[name="returns"]:checked')?.value,
    choose: (value: string) => click(`input[name="returns"][value="${value}"]`),
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    inside: () => all('.service li'),
    outside: () => all('.json li'),
    totals: () => all('.total'),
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

const orders = 'select po1_0.id,po1_0.customer_id,po1_0.item from purchase_order po1_0';
const customer = 'select c1_0.id,c1_0.name from customer c1_0 where c1_0.id=?';
const five = Array<string>(5).fill(customer);

// What the recording holds for each service, written out.
const ways = [
  {
    returns: 'entities',
    inside: 1,
    wrong: 6,
    service: [orders],
    json: five,
    why: 'Jackson called getCustomerName()',
  },
  {
    returns: 'records',
    inside: 6,
    wrong: 1,
    service: [orders, ...five],
    json: [],
    why: 'the timer now sees it',
  },
] as const;

describe('Find what is slow first', () => {
  afterEach(() => localStorage.clear());

  it('starts on the entities and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.returns()).toBe('entities');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.inside()).toEqual([]);
    expect(lesson.outside()).toEqual([]);
    expect(lesson.totals()).toEqual(['? queries', '? queries']);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays a service that returns $returns', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.returns);
    await lesson.predict(recorded.inside);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.inside}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.inside()).toEqual(recorded.service);
    expect(lesson.outside()).toEqual(recorded.json);
    expect(lesson.totals()).toEqual([
      `${recorded.inside} ${recorded.inside === 1 ? 'query' : 'queries'}`,
      '6 queries',
    ]);
    expect(lesson.code()).toEqual([recording[recorded.returns], recording.order]);
  });

  it.each(ways)('corrects a wrong prediction for $returns', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.returns);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.inside}.`);
  });

  it('asks for a new prediction when the service changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    await lesson.choose('records');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.inside()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('spring.jpa.open-in-view=false');
    expect(lesson.doneWhen()).toContain('answers 200');
    expect(lesson.solutionCode()).toEqual([
      recording.customer,
      recording.order,
      recording.repository,
      recording.interface,
      recording.records,
      recording.controller,
      recording.properties,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('find-what-is-slow-first')).toBe(false);

    await lesson.run();

    expect(progress.isDone('find-what-is-slow-first')).toBe(true);
  });
});
