import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { TellTheOthers } from './tell-the-others';

async function render() {
  const fixture = TestBed.createComponent(TellTheOthers);
  fixture.componentRef.setInput('slug', 'tell-the-others');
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
    from: () => host.querySelector<HTMLInputElement>('input[name="from"]:checked')?.value,
    choose: (from: string) => click(`input[name="from"][value="${from}"]`),
    predict: (count: number) => click(`input[name="prediction"][value="${count}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    moments: () => all('.startup li'),
    listeners: () => all('.listeners li'),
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

// What the recording holds for each publisher, written out.
const ways = [
  {
    from: 'postConstruct',
    heard: 1,
    wrong: 2,
    moments: [
      'RatesLoader publishes RatesLoaded PriceBoard is not a listener yet',
      'AuditLog hears it',
      'Every bean is made. Now @EventListener methods are listeners',
      'The application has started',
    ],
    listeners: [
      'AuditLog implements ApplicationListener heard it',
      'PriceBoard @EventListener never heard it',
    ],
    why: 'not a listener yet',
  },
  {
    from: 'runner',
    heard: 2,
    wrong: 1,
    moments: [
      'Every bean is made. Now @EventListener methods are listeners',
      'The application has started',
      'RatesAtStartup publishes RatesLoaded',
      'AuditLog hears it',
      'PriceBoard hears it',
    ],
    listeners: [
      'AuditLog implements ApplicationListener heard it',
      'PriceBoard @EventListener heard it',
    ],
    why: 'after the application has started',
  },
] as const;

describe('Tell the others', () => {
  afterEach(() => localStorage.clear());

  it('starts on @PostConstruct and shows nothing before the run', async () => {
    const lesson = await render();

    expect(lesson.from()).toBe('postConstruct');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.moments()).toEqual([]);
    expect(lesson.listeners()).toEqual([
      'AuditLog implements ApplicationListener ?',
      'PriceBoard @EventListener ?',
    ]);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays a publisher in $from', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.from);
    await lesson.predict(recorded.heard);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.heard}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.moments()).toEqual(recorded.moments);
    expect(lesson.listeners()).toEqual(recorded.listeners);
    expect(lesson.code()).toEqual([
      recording[recorded.from],
      recording.annotated,
      recording.interface,
      recording.event,
    ]);
  });

  it.each(ways)('corrects a wrong prediction for $from', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.from);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${recorded.wrong}. It was ${recorded.heard}.`);
  });

  it('asks for a new prediction when the publisher changes', async () => {
    const lesson = await render();
    await lesson.predict(1);
    await lesson.run();

    await lesson.choose('runner');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.moments()).toEqual([]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('publish an event from @PostConstruct');
    expect(lesson.doneWhen()).toContain('PriceBoard shows the new rates');
    expect(lesson.solutionCode()).toEqual([
      recording.event,
      recording.runner,
      recording.annotated,
      recording.interface,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(1);
    expect(progress.isDone('tell-the-others')).toBe(false);

    await lesson.run();

    expect(progress.isDone('tell-the-others')).toBe(true);
  });
});
