import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { CreateAndRunYourFirstApplication } from './create-and-run-your-first-application';
import recording from './recording.json';

const slug = 'create-and-run-your-first-application';

async function render() {
  const fixture = TestBed.createComponent(CreateAndRunYourFirstApplication);
  fixture.componentRef.setInput('slug', slug);
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null | undefined) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const all = (selector: string) => [...host.querySelectorAll(selector)].map(clean);
  const click = async (element: HTMLElement | null | undefined) => {
    element?.click();
    await fixture.whenStable();
  };
  const button = (label: string) =>
    [...host.querySelectorAll<HTMLButtonElement>('.where button')].find(
      (item) => clean(item) === label,
    );
  return {
    all,
    predict: (guess: string) =>
      click(host.querySelector<HTMLElement>(`input[name="prediction"][value="${guess}"]`)),
    run: () => click(host.querySelector<HTMLElement>('.run')),
    add: (file: string) => click(button(file)),
    pressed: () => all('.where button[aria-pressed="true"]'),
    files: () => all('.project li'),
    address: () => clean(host.querySelector('.address')),
    page: () => all('.page p'),
    status: () => clean(host.querySelector('.reply-status output')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    result: () => clean(host.querySelector('.why[aria-live="polite"]')),
    code: () =>
      [...host.querySelectorAll('[aria-labelledby="code-title"] app-code-sample code')].map(
        (code) => code.textContent,
      ),
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
    buildIt: () => clean(host.querySelector('app-build-it')),
    text: () => clean(host),
  };
}

describe('Create and run your first application', () => {
  afterEach(() => localStorage.clear());

  it('shows nothing of the answer before the run', async () => {
    const lesson = await render();

    expect(lesson.address()).toBe('localhost:8080');
    expect(lesson.page()).toEqual(['?']);
    expect(lesson.status()).toBe('?');
    expect(lesson.result()).toBe('');
    expect(lesson.files()).toHaveLength(3);
  });

  it('replays the error page of the new project, and counts the lesson as done', async () => {
    const lesson = await render();
    await lesson.predict('An error page');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(false);

    await lesson.run();

    expect(lesson.verdict()).toBe('Right: an error page.');
    expect(lesson.page()).toEqual(recording.newProject.lines);
    expect(lesson.status()).toBe('404');
    expect(TestBed.inject(Progress).isDone(slug)).toBe(true);
  });

  it.each(['A welcome page', 'Nothing: it has already ended'])(
    'corrects the guess “%s”',
    async (guess) => {
      const lesson = await render();
      await lesson.predict(guess);
      await lesson.run();

      expect(lesson.verdict()).toBe('Not quite: you see an error page.');
      expect(lesson.status()).toBe('404');
    },
  );

  it.each([
    ['A new Java class', 'Yes.'],
    ['pom.xml', 'Not there.'],
    ['application.properties', 'Not there.'],
  ])('then asks where to write the answer: %s', async (file, verdict) => {
    const lesson = await render();
    await lesson.predict('An error page');
    await lesson.run();

    await lesson.add(file);

    expect(lesson.pressed()).toEqual([file]);
    expect(lesson.result()).toContain(verdict);
    expect(lesson.files().at(-1)).toContain('HelloController.java');
    expect(lesson.address()).toBe('localhost:8080/hello');
    expect(lesson.page()).toEqual(recording.withController.lines);
    expect(lesson.status()).toBe('200');
  });

  it('shows the recorded code, the commands to run and the recorded solution', async () => {
    const lesson = await render();

    expect(lesson.code()).toEqual([recording.application, recording.controller]);
    expect(lesson.text()).toContain('./mvnw spring-boot:run');
    expect(lesson.buildIt()).toContain('localhost:8080/bye');
    expect(lesson.solutionCode()).toEqual([recording.solution]);
  });
});
