import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { SaveAndSendTogether } from './save-and-send-together';

async function render() {
  const fixture = TestBed.createComponent(SaveAndSendTogether);
  fixture.componentRef.setInput('slug', 'save-and-send-together');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const lives = () => [...host.querySelectorAll('.life')];
  const table = (life: Element, index: number) =>
    [...(life.querySelectorAll('app-db-table')[index]?.querySelectorAll('tbody tr') ?? [])].map(
      (row) => [...row.querySelectorAll('td')].map(clean).join(' | '),
    );
  return {
    way: () => host.querySelector<HTMLInputElement>('input[name="shop"]:checked')?.value,
    choose: (way: string) => click(`input[name="shop"][value="${way}"]`),
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    orders: () => lives().map((life) => table(life, 0)),
    outbox: () => lives().map((life) => table(life, 1)),
    warehouse: () =>
      lives().map((life) => [...life.querySelectorAll('.queue li')].map((li) => clean(li))),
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

// What the recording holds for each shop, written out.
const ways = [
  {
    way: 'send',
    got: 0,
    wrong: 1,
    outbox: [[], []],
    warehouse: [['nothing'], ['nothing']],
    why: 'nothing that says',
  },
  {
    way: 'beforeSend',
    got: 1,
    wrong: 0,
    outbox: [['1 | coffee | no'], ['1 | coffee | yes']],
    warehouse: [['nothing'], ['coffee']],
    why: 'in the same transaction',
  },
  {
    way: 'beforeMark',
    got: 2,
    wrong: 1,
    outbox: [['1 | coffee | no'], ['1 | coffee | yes']],
    warehouse: [['coffee'], ['coffee', 'coffee']],
    why: 'could not know',
  },
] as const;

describe('Save and send together', () => {
  afterEach(() => localStorage.clear());

  it('starts on sending after the commit and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('send');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.orders()).toEqual([['?'], ['?']]);
    expect(lesson.warehouse()).toEqual([['?'], ['?']]);
    expect(lesson.result()).toBe('');
    expect(lesson.code()).toEqual([recording.send, recording.warehouse]);
  });

  it.each(ways)('replays the two lives of $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.got);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.got}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.orders()).toEqual([['1 | coffee'], ['1 | coffee']]);
    expect(lesson.outbox()).toEqual(recorded.outbox);
    expect(lesson.warehouse()).toEqual(recorded.warehouse);
    expect(lesson.code()).toEqual(
      recorded.way === 'send'
        ? [recording.send, recording.warehouse]
        : [recording.outbox, recording.relay, recording.warehouse],
    );
  });

  it.each(ways)('corrects a wrong prediction for $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.got}.`);
  });

  it('asks for a new prediction when the shop changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    await lesson.choose('beforeMark');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.orders()).toEqual([['?'], ['?']]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Runtime.getRuntime().halt(1)');
    expect(lesson.doneWhen()).toContain('sent: coffee');
    expect(lesson.solutionCode()).toEqual([
      recording.buildProperties,
      recording.buildSchema,
      recording.buildApp,
      recording.buildShop,
      recording.buildRelay,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('save-and-send-together')).toBe(false);

    await lesson.run();

    expect(progress.isDone('save-and-send-together')).toBe(true);
  });
});
