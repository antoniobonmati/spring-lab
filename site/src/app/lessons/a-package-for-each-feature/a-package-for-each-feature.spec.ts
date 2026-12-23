import { TestBed } from '@angular/core/testing';
import { Progress } from '../../progress';
import { APackageForEachFeature } from './a-package-for-each-feature';
import recording from './recording.json';

async function render() {
  const fixture = TestBed.createComponent(APackageForEachFeature);
  fixture.componentRef.setInput('slug', 'a-package-for-each-feature');
  await fixture.whenStable();
  const host: HTMLElement = fixture.nativeElement;
  const clean = (element: Element | null) =>
    element?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const click = async (selector: string) => {
    host.querySelector<HTMLElement>(selector)?.click();
    await fixture.whenStable();
  };
  return {
    choose: (variant: string) => click(`input[name="variant"][value="${variant}"]`),
    predict: (guess: string) => click(`input[name="prediction"][value="${guess}"]`),
    run: () => click('.run'),
    runDisabled: () => host.querySelector<HTMLButtonElement>('.run')?.disabled,
    code: () =>
      [...host.querySelectorAll('[setup] app-code-sample code')].map((code) => code.textContent),
    tree: () =>
      [...host.querySelectorAll('.folder')].map((folder) =>
        [...folder.querySelectorAll('h3, li')].map(clean),
      ),
    result: () => clean(host.querySelector('.result')),
    verdict: () => clean(host.querySelector('.why[aria-live="polite"] h2')),
    answer: () => clean(host.querySelector('.why[aria-live="polite"]')),
    solutionOpen: () => host.querySelector<HTMLDetailsElement>('app-build-it details')?.open,
    solutionCode: () =>
      [...host.querySelectorAll('app-build-it details code')].map((code) => code.textContent),
  };
}

const open = 'public';
const closed = 'its package only';

const variants = [
  {
    variant: 'layers',
    repository: recording.layeredRepository,
    guess: '90 €',
    tree: [
      ['controller', `BillingController ${open}`, `OrderController ${open}`],
      ['model', `Order ${open}`],
      ['repository', `OrderRepository ${open}`],
      ['service', `OrderService ${open}`],
    ],
    result: 'GET /bill answers 90, so 90 € are billed',
    verdict: 'Right: the bill says 90 €.',
    says: 'public for everybody',
  },
  {
    variant: 'open',
    repository: recording.openRepository,
    guess: '90 €',
    tree: [
      ['billing', `BillingController ${open}`],
      [
        'orders',
        `Order ${open}`,
        `OrderController ${open}`,
        `OrderRepository ${open}`,
        `OrderService ${open}`,
      ],
    ],
    result: 'GET /bill answers 90, so 90 € are billed',
    verdict: 'Right: the bill says 90 €.',
    says: 'nothing else changed',
  },
  {
    variant: 'closed',
    repository: recording.repository,
    guess: 'It does not compile',
    tree: [
      ['billing', `BillingController ${open}`],
      [
        'orders',
        `Order ${closed}`,
        `OrderController ${closed}`,
        `OrderRepository ${closed}`,
        `OrderService ${open}`,
      ],
    ],
    result: `The compiler says: ${recording.runs.closed.error.replaceAll('springlab.apackageforeachfeature.closed.', '')}`,
    verdict: 'Right: it does not compile.',
    says: '60 €',
  },
] as const;

describe('A package for each feature', () => {
  afterEach(() => localStorage.clear());

  it('shows the classes by layer and asks what the bill says', async () => {
    const lesson = await render();

    expect(lesson.tree()).toEqual(variants[0].tree);
    expect(lesson.code()).toEqual([recording.layeredRepository, recording.shortcut]);
    expect(lesson.result()).toBe('GET /bill ?');
    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it.each(variants)('replays the shortcut: $variant', async (recorded) => {
    const lesson = await render();
    await lesson.choose(recorded.variant);
    expect(lesson.tree()).toEqual(recorded.tree);
    expect(lesson.code()).toEqual([recorded.repository, recording.shortcut]);

    await lesson.predict(recorded.guess);
    await lesson.run();

    expect(lesson.result()).toBe(recorded.result);
    expect(lesson.verdict()).toBe(recorded.verdict);
    expect(lesson.answer()).toContain(recorded.says);
  });

  it('corrects a wrong prediction, and asks again for another layout', async () => {
    const lesson = await render();
    await lesson.predict('60 €');
    await lesson.run();
    expect(lesson.verdict()).toBe('You said “60 €”. The bill says 90 €.');

    await lesson.choose('closed');

    expect(lesson.runDisabled()).toBe(true);
    expect(lesson.answer()).toBe('');
  });

  it('ends with a hidden solution made of the recorded files', async () => {
    const lesson = await render();

    expect(lesson.solutionOpen()).toBe(false);
    expect(lesson.solutionCode()).toEqual([
      recording.buildRepository,
      recording.buildService,
      recording.buildController,
    ]);
  });

  it('counts the lesson as done on the first run, not before', async () => {
    const lesson = await render();
    await lesson.predict('90 €');
    expect(TestBed.inject(Progress).isDone('a-package-for-each-feature')).toBe(false);

    await lesson.run();

    expect(TestBed.inject(Progress).isDone('a-package-for-each-feature')).toBe(true);
  });
});
