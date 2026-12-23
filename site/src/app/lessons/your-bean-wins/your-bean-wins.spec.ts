import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import recording from './recording.json';
import { YourBeanWins } from './your-bean-wins';

async function render() {
  const fixture = TestBed.createComponent(YourBeanWins);
  fixture.componentRef.setInput('slug', 'your-bean-wins');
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
    predict: (answer: string) => click(`input[name="prediction"][value="${answer}"]`),
    predictions: () => host.querySelectorAll('input[name="prediction"]:checked').length,
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    boot: () => clean(host.querySelector('.check .verdict')),
    report: () => clean(host.querySelector('.check .said')),
    mappers: () =>
      [...host.querySelectorAll('.mapper')].map((mapper) =>
        [...mapper.children].map(clean).join(' · '),
      ),
    response: () => clean(host.querySelector('output')),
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
    solutionMarks: () => all('app-build-it mark'),
    task: () => clean(host.querySelector('app-build-it .task')),
    doneWhen: () => clean(host.querySelector('app-build-it .done')),
  };
}

const camel = '{"firstName":"Ana"}';
const snake = '{"first_name":"Ana"}';
const snakeNulls = '{"first_name":"Ana","nick_name":null}';

const camelAnswer = 'camelCase, null left out';
const snakeAnswer = 'snake_case, null left out';
const nullsAnswer = 'snake_case, null kept';

const boots = "jacksonJsonMapper · Spring Boot's · @Primary · writes /me";

// What the recording holds for each way, written out.
const ways = [
  {
    way: 'none',
    body: snakeNulls,
    answer: nullsAnswer,
    boot: 'Yes',
    mappers: [boots],
    why: 'made the only mapper',
    code: recording.person,
    marks: [],
  },
  {
    way: 'jsonMapper',
    body: camel,
    answer: camelAnswer,
    boot: 'No',
    mappers: ['mapper · yours · writes /me'],
    why: 'it wins everything',
    code: recording.jsonMapper,
    marks: ['JsonMapper mapper()'],
  },
  {
    way: 'objectMapper',
    body: snakeNulls,
    answer: nullsAnswer,
    boot: 'Yes',
    mappers: ['mapper · yours · ignored by the web layer', boots],
    why: 'Your bean does not win',
    code: recording.objectMapper,
    marks: ['ObjectMapper mapper()'],
  },
  {
    way: 'customizer',
    body: snake,
    answer: snakeAnswer,
    boot: 'Yes',
    mappers: [boots],
    why: 'You replaced nothing',
    code: recording.customizer,
    marks: ['JsonMapperBuilderCustomizer'],
  },
] as const;

describe('Your bean wins', () => {
  afterEach(() => localStorage.clear());

  it('starts on your JsonMapper and shows nothing of the run', async () => {
    const lesson = await render();

    expect(lesson.way()).toBe('jsonMapper');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.boot()).toBe('?');
    expect(lesson.mappers()).toEqual(['']);
    expect(lesson.response()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it.each(ways)('replays the request with $way', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.way);
    await lesson.predict(recorded.answer);
    await lesson.run();

    expect(lesson.verdict()).toBe(`Right: ${recorded.answer}.`);
    expect(lesson.result()).toContain(recorded.why);
    expect(lesson.boot()).toBe(recorded.boot);
    expect(lesson.report()).toBe(recording.runs[recorded.way].report);
    expect(lesson.mappers()).toEqual(recorded.mappers);
    expect(lesson.response()).toBe(recorded.body);
    expect(lesson.code()).toEqual([recording.setting, recorded.code, recording.controller]);
    expect(lesson.marked()).toEqual(recorded.marks);
  });

  it('corrects a wrong prediction', async () => {
    const lesson = await render();
    await lesson.predict(snakeAnswer);
    await lesson.run();

    expect(lesson.verdict()).toBe(`You said ${snakeAnswer}. It answered in ${camelAnswer}.`);
  });

  it('asks for a new prediction when the way changes', async () => {
    const lesson = await render();
    await lesson.predict(camelAnswer);
    await lesson.run();

    await lesson.choose('customizer');

    expect(lesson.predictions()).toBe(0);
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.response()).toBe('?');
    expect(lesson.result()).toBe('');
  });

  it('ends with a task to build, whose hidden solution is the recorded code', async () => {
    const lesson = await render();

    expect(lesson.task()).toContain('Step 2: replace that bean with a customizer');
    expect(lesson.doneWhen()).toContain(camel);
    expect(lesson.doneWhen()).toContain(snake);
    expect(lesson.solutionCode()).toEqual([recording.jsonMapper, recording.customizer]);
    expect(lesson.solutionMarks()).toEqual(['JsonMapper mapper()', 'JsonMapperBuilderCustomizer']);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    const progress = TestBed.inject(Progress);
    await lesson.predict(camelAnswer);
    expect(progress.isDone('your-bean-wins')).toBe(false);

    await lesson.run();

    expect(progress.isDone('your-bean-wins')).toBe(true);
  });
});
