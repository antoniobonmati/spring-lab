import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { AFreshObjectEveryTime } from './a-fresh-object-every-time';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(AFreshObjectEveryTime);
  fixture.componentRef.setInput('slug', 'a-fresh-object-every-time');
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
    way: () => host.querySelector<HTMLInputElement>('input[name="way"]:checked')?.value,
    choose: (way: string) => click(`input[name="way"][value="${way}"]`),
    predict: (guess: number) => click(`input[name="prediction"][value="${guess}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    standIn: () => clean(host.querySelector('.stand-in code')),
    // For each of the two writes, what each draft it used received.
    writes: () =>
      [...host.querySelectorAll('.write')].map((write) =>
        [...write.querySelectorAll('.draft')].map((draft) =>
          [...draft.querySelectorAll('h4, li, p')].map(clean),
        ),
      ),
    returned: () => all('.write output'),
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

const tea = 'add("tea")';
const cake = 'add("cake")';

// What the recording holds for each way, written out.
const ways = [
  {
    way: 'proxy',
    returns: 0,
    wrong: 2,
    standIn: 'Draft$$SpringCGLIB',
    writes: [
      [
        ['Draft #1', tea, '1 line'],
        ['Draft #2', cake, '1 line'],
        ['Draft #3', 'size()', '0 lines'],
      ],
      [
        ['Draft #4', tea, '1 line'],
        ['Draft #5', cake, '1 line'],
        ['Draft #6', 'size()', '0 lines'],
      ],
    ],
    why: 'Each method call on the proxy asks the container for the bean',
    marks: ['proxyMode = ScopedProxyMode.TARGET_CLASS'],
  },
  {
    way: 'provider',
    returns: 2,
    wrong: 0,
    standIn: 'DependencyObjectProvider',
    writes: [
      [['Draft #1', tea, cake, 'size()', '2 lines']],
      [['Draft #2', tea, cake, 'size()', '2 lines']],
    ],
    why: 'getObject() asks the container once',
    marks: ['drafts.getObject()'],
  },
  {
    way: 'lookup',
    returns: 2,
    wrong: 1,
    standIn: 'LookupDesk$$SpringCGLIB',
    writes: [
      [['Draft #1', tea, cake, 'size()', '2 lines']],
      [['Draft #2', tea, cake, 'size()', '2 lines']],
    ],
    why: 'Spring made a subclass of LookupDesk',
    marks: ['@Lookup'],
  },
] as const;

describe('A fresh object every time', () => {
  afterEach(() => localStorage.clear());

  it('starts on the proxy and shows no object before the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('proxy');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.standIn()).toBe('?');
    expect(lesson.writes()).toEqual([[], []]);
    expect(lesson.returned()).toEqual(['?', '?']);
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays the objects made with $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.returns);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.returns}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.standIn()).toBe(recorded.standIn);
    expect(lesson.writes()).toEqual(recorded.writes);
    expect(lesson.returned()).toEqual([`${recorded.returns}`, `${recorded.returns}`]);
  });

  it.each(ways)('corrects a wrong prediction for $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.wrong);
    await lesson.run();

    expect(lesson.verdict()).toBe(
      `You said ${recorded.wrong}. write() returned ${recorded.returns}.`,
    );
  });

  it.each(ways)('shows the recorded code of $way and marks it', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);

    const run = recording.runs[recorded.way];
    expect(lesson.code()).toEqual([run.declaration, run.desk, recording.draft]);
    expect(lesson.marked()).toEqual(recorded.marks);
  });

  it('asks for a new prediction when the way changes', async () => {
    const lesson = await render();
    await lesson.predict(0);
    await lesson.run();

    await lesson.choose('provider');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.standIn()).toBe('?');
    expect(lesson.writes()).toEqual([[], []]);
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('give Note proxyMode = ScopedProxyMode.TARGET_CLASS');
    expect(lesson.task()).toContain('Step 2: remove proxyMode');
    expect(lesson.doneWhen()).toContain('0 in step 1 and 2 in step 2');
    expect(lesson.solutionCode()).toEqual([recording.note, recording.noteController]);
    expect(lesson.solutionMarks()).toEqual(['notes.getObject()']);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(2);
    expect(progress.isDone('a-fresh-object-every-time')).toBe(false);

    await lesson.run();

    expect(progress.isDone('a-fresh-object-every-time')).toBe(true);
  });
});
