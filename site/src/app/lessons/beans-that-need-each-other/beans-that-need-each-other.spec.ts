import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { BeansThatNeedEachOther } from './beans-that-need-each-other';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(BeansThatNeedEachOther);
  fixture.componentRef.setInput('slug', 'beans-that-need-each-other');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const checked = (name: string) =>
    host.querySelector<HTMLInputElement>(`input[name="${name}"]:checked`)?.value;
  return {
    setup: () => [checked('wiring'), checked('setting')],
    set: async (wiring: string, setting: string) => {
      await click(`input[name="wiring"][value="${wiring}"]`);
      await click(`input[name="setting"][value="${setting}"]`);
    },
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    needs: () => all('.graph .need'),
    // The steps and the end of the start that creates one of the two beans first.
    orderFirst: () => all('.start:nth-of-type(1) .step'),
    invoiceFirst: () => all('.start:nth-of-type(2) .step'),
    ends: () => all('.start .end'),
    failures: () => all('.start .failure'),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () => [...host.querySelectorAll('app-code-behind code')].map((code) => code.textContent),
    marked: () => all('app-code-behind mark'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionMarks: () => all('app-build-it mark'),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const order = 'OrderService(InvoiceService invoices)';
const invoice = 'InvoiceService(OrderService orders)';
const starts = 'It starts';
const never = 'It does not start';
const depends = 'It depends on which is created first';

// What the recording holds for each combination, written out.
const combinations = [
  {
    wiring: 'constructors',
    setting: 'default',
    answer: never,
    marks: [order, invoice],
    why: 'no setting helps',
  },
  {
    wiring: 'constructors',
    setting: 'allowed',
    answer: never,
    marks: [order, invoice],
    why: 'no setting helps',
  },
  {
    wiring: 'fields',
    setting: 'default',
    answer: never,
    marks: ['@Autowired', '@Autowired'],
    why: 'Spring Boot refuses by default',
  },
  {
    wiring: 'fields',
    setting: 'allowed',
    answer: starts,
    marks: ['@Autowired', '@Autowired'],
    why: 'works in either order',
  },
  {
    wiring: 'mixed',
    setting: 'default',
    answer: never,
    marks: [order, '@Autowired'],
    why: 'not enough',
  },
  {
    wiring: 'mixed',
    setting: 'allowed',
    answer: depends,
    marks: [order, '@Autowired'],
    why: 'start or fail on the order of creation',
  },
] as const;

const ends = {
  [starts]: ['Starts', 'Starts'],
  [never]: ['Does not start', 'Does not start'],
  [depends]: ['Does not start', 'Starts'],
};

describe('Beans that need each other', () => {
  afterEach(() => localStorage.clear());

  it('starts with one constructor, one field and the cycle allowed, and shows no start', async () => {
    const lesson = await render();

    expect(lesson.setup()).toEqual(['mixed', 'allowed']);
    expect(lesson.needs()).toEqual(['↓ constructor', '↑ field']);
    expect(lesson.runDisabled()).toBe(true);
    expect([lesson.orderFirst(), lesson.invoiceFirst()]).toEqual([['?'], ['?']]);
    expect(lesson.ends()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it.each(combinations)('replays $wiring with the setting $setting', async (recorded) => {
    const lesson = await render();
    await lesson.set(recorded.wiring, recorded.setting);
    await lesson.predict(recorded.answer);
    await lesson.run();

    const run = recording.runs[`${recorded.wiring}-${recorded.setting}`];
    expect(lesson.verdict()).toBe(`Right: ${recorded.answer.replace('It', 'it')}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.ends()).toEqual(ends[recorded.answer]);
    expect(lesson.failures()).toEqual(
      [run.orderFirst.error, run.invoiceFirst.error].filter((error) => error !== null),
    );
    expect(lesson.orderFirst()).toHaveLength(run.orderFirst.steps.length);
    expect(lesson.invoiceFirst()).toHaveLength(run.invoiceFirst.steps.length);
    expect(lesson.marked()).toEqual(recorded.marks);
    expect(lesson.code()).toEqual([
      recording.code[recorded.wiring].order,
      recording.code[recorded.wiring].invoice,
    ]);
  });

  it('shows the steps of both orders, so the difference can be read', async () => {
    const lesson = await render();
    await lesson.predict(depends);
    await lesson.run();

    expect(lesson.orderFirst()).toEqual([
      'Spring starts OrderService',
      'Spring starts InvoiceService',
      'InvoiceService object exists',
    ]);
    expect(lesson.invoiceFirst()).toEqual([
      'Spring starts InvoiceService',
      'InvoiceService object exists',
      'Spring starts OrderService',
      'OrderService object exists',
      'OrderService is ready',
      'InvoiceService is ready',
    ]);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict(starts);
    await lesson.run();

    expect(lesson.verdict()).toBe(
      'You said it starts. In fact, it depends on which is created first.',
    );
  });

  it('asks for a new prediction when the setup changes', async () => {
    const lesson = await render();
    await lesson.predict(depends);
    await lesson.run();

    await lesson.set('fields', 'allowed');

    expect(lesson.needs()).toEqual(['↓ field', '↑ field']);
    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.result()).toBe('');
    expect(lesson.ends()).toEqual([]);
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: make it start by adding one annotation');
    expect(lesson.doneWhen()).toContain('form a cycle');
    expect(lesson.doneWhen()).toContain('Invoice for order 1');
    expect(lesson.solutionCode()).toEqual([
      recording.lazyOrder,
      recording.lazyInvoice,
      recording.orderController,
    ]);
    expect(lesson.solutionMarks()).toEqual(['@Lazy']);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(starts);
    expect(progress.isDone('beans-that-need-each-other')).toBe(false);

    await lesson.run();

    expect(progress.isDone('beans-that-need-each-other')).toBe(true);
  });
});
