import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { LoadedTooLate } from './loaded-too-late';

async function render() {
  const fixture = TestBed.createComponent(LoadedTooLate);
  fixture.componentRef.setInput('slug', 'loaded-too-late');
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
    call: () => checked('call'),
    place: () => checked('place'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    predict: (result: string) => click(`input[name="prediction"][value="${result}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    gives: () => clean(host.querySelector('.gives output')),
    signedIn: () => clean(host.querySelector('.signed')),
    owner: () => clean(host.querySelector('.owner')),
    behind: () => clean(host.querySelector('.behind')),
    sent: () => all('.sent code'),
    verdict: () => clean(host.querySelector('.why h2')),
    result: () => clean(host.querySelector('.why')),
    code: () =>
      [...host.querySelectorAll('app-code-behind app-code-sample code')].map(
        (code) => code.textContent,
      ),
    marked: () => all('app-code-behind mark'),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it app-code-sample code')].map(
        (code) => code.textContent,
      ),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const order = 'select po1_0.id,po1_0.customer_id from purchase_order po1_0 where po1_0.id=?';
const customer = 'select c1_0.id,c1_0.email from customer c1_0 where c1_0.id=?';
const byClass = 'if (o == null || getClass() != o.getClass()) return false;';
const byEmail = 'return Objects.equals(email, ((Customer) o).email);';

// What the recording holds for each comparison, written out.
const cases = [
  {
    call: 'signedIn',
    place: 'inside',
    gives: 'false',
    sent: [order],
    why: 'just a wrong answer',
    marks: ['return signedIn.equals(owner);', byClass],
  },
  {
    call: 'signedIn',
    place: 'after',
    gives: 'false',
    sent: [order],
    why: 'nothing told you',
    marks: ['return signedIn.equals(orders.ownerOf(orderId));', byClass],
  },
  {
    call: 'owner',
    place: 'inside',
    gives: 'true',
    sent: [order, customer],
    why: 'passes the call to it',
    marks: ['return owner.equals(signedIn);', byEmail],
  },
  {
    call: 'owner',
    place: 'after',
    gives: 'LazyInitializationException',
    sent: [order],
    why: 'is closed',
    marks: ['return orders.ownerOf(orderId).equals(signedIn);', byEmail],
  },
] as const;

describe('Loaded too late', () => {
  afterEach(() => localStorage.clear());

  it('starts on signedIn.equals(owner) inside and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.call()).toBe('signedIn');
    expect(lesson.place()).toBe('inside');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.gives()).toBe('?');
    expect(lesson.behind()).toBe('');
    expect(lesson.sent()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it.each(cases)('replays $call.equals $place the transaction', async (recorded) => {
    const lesson = await render();
    await lesson.choose('call', recorded.call);
    await lesson.choose('place', recorded.place);
    await lesson.predict(recorded.gives);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.gives}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.gives()).toBe(recorded.gives);
    expect(lesson.sent()).toEqual(recorded.sent);
    expect(lesson.signedIn()).toContain(recording.email);
    expect(lesson.signedIn()).toContain(
      recorded.call === 'signedIn' ? 'equals runs here: this' : 'passed as o',
    );
    expect(lesson.owner()).toContain('Customer$HibernateProxy');
    expect(lesson.owner()).toContain('email: null');
    expect(lesson.behind()).toBe(
      recorded.sent.length === 2 ? `Loaded behind it: Customer, ${recording.email}` : '',
    );
    expect(lesson.code()).toEqual([recording[recorded.place], recording.customer, recording.order]);
    expect(lesson.marked()).toEqual([...recorded.marks, '@ManyToOne(fetch = FetchType.LAZY)']);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict('true');
    await lesson.run();

    expect(lesson.verdict()).toBe('You said true. It was false.');
  });

  it.each([
    ['call', 'owner'],
    ['place', 'after'],
  ])('asks for a new prediction when the %s changes', async (name, value) => {
    const lesson = await render();
    await lesson.predict('false');
    await lesson.run();

    await lesson.choose(name, value);

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.gives()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: make both comparisons true');
    expect(lesson.doneWhen()).toContain('inside: true true, after: true');
    expect(lesson.solutionCode()).toEqual([
      recording.fixedCustomer,
      recording.fixedOrder,
      recording.check,
      recording.runner,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict('true');
    expect(progress.isDone('loaded-too-late')).toBe(false);

    await lesson.run();

    expect(progress.isDone('loaded-too-late')).toBe(true);
  });
});
