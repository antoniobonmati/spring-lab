import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { ControllerServiceRepository } from './controller-service-repository';
import recording from './recording.json';

const slug = 'controller-service-repository';

async function render() {
  const fixture = TestBed.createComponent(ControllerServiceRepository);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const codes = (selector: string) =>
    [...host.querySelectorAll(selector)].map((code) => code.textContent);
  return {
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    choose: (name: string, value: string) => click(`input[name="${name}"][value="${value}"]`),
    all,
    text: (selector: string) => clean(host.querySelector(selector)),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    code: () => codes('[aria-labelledby="code-title"] app-code-sample code'),
    solutionCode: () => codes('app-build-it details app-code-sample code'),
  };
}

describe('Controller, service, repository', () => {
  afterEach(() => localStorage.clear());

  it('shows the three classes and no response before the run', async () => {
    const lesson = await render();

    expect(lesson.all('.layers h3')).toEqual(['BookController', 'BookService', 'BookRepository']);
    expect(lesson.text('.chosen .above')).toBe('@Service');
    expect(lesson.text('.response output')).toBe('?');
    expect(lesson.verdict()).toBe('');
  });

  it('answers on the run, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('Nothing more');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: nothing more.');
    expect(lesson.text('.response output')).toBe(`200 ${recording.runs[0].body}`);
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['It saves what its methods change', 'It checks what its methods receive'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: it does nothing more.');
    },
  );

  it('then answers the same with @Component, and does not start with nothing', async () => {
    const lesson = await render();
    await lesson.predict('Nothing more');
    await lesson.run();

    await lesson.choose('above', '@Component');
    expect(lesson.text('.chosen .above')).toBe('@Component');
    expect(lesson.text('.response output')).toBe(`200 ${recording.runs[1].body}`);
    expect(lesson.code()[1]).toBe(recording.component);

    await lesson.choose('above', 'nothing');
    expect(lesson.text('.chosen .above')).toBe('no annotation');
    expect(lesson.text('.response output')).toBe(`Did not start: ${recording.runs[2].problem}`);
    expect(lesson.code()[1]).toBe(recording.plain);
  });

  it('shows the recorded code and solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.controller, recording.service, recording.repository]);
    expect(lesson.solutionCode()).toEqual([
      recording.solutionService,
      recording.solutionController,
    ]);
  });

  it('gives the answer that the recorded run bears out', () => {
    const [service, component] = ['@Service', '@Component'].map((above) => {
      const { started, status, body } = recording.runs.find((run) => run.above === above)!;
      return { started, status, body };
    });
    expect(service).toEqual(component);
  });
});
