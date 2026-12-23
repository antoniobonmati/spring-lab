import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Application = keyof typeof recording.runs;

const APPLICATIONS: readonly SettingOption<Application>[] = [
  { value: 'none', label: 'says nothing about it' },
  { value: 'annotated', label: 'has @CrossOrigin on the controller' },
  { value: 'rules', label: 'allows the shop in its security rules' },
];

const CODE: Record<Application, { readonly code: string; readonly mark: string }> = {
  none: { code: recording.controller, mark: '@GetMapping("/orders")' },
  annotated: { code: recording.annotatedController, mark: '@CrossOrigin' },
  rules: { code: recording.shopMayCall, mark: 'http.cors(Customizer.withDefaults());' },
};

const OUTCOMES = ['Only the script', 'The shop and the script', 'All three'] as const;
type Outcome = (typeof OUTCOMES)[number];

const FACTS: Record<Outcome, string> = {
  'Only the script': 'only the script gets the orders',
  'The shop and the script': 'the shop and the script get the orders',
  'All three': 'all three get the orders',
};

const EXPLANATIONS: Record<Application, string> = {
  none: 'A browser first asks whether the page may send the request, with an OPTIONS request that carries no password. The rules want a sign-in for everything, so it gets 401, and the real request is never sent.',
  annotated:
    '@CrossOrigin is read by Spring MVC, which sits behind the security filters. The question the browser asks first carries no password, so a filter answers 401 before the annotation is looked at.',
  rules:
    'http.cors() lets Spring Security answer the browser’s question before asking anybody to sign in. It allows one origin, so the other page is refused with 403. The script was never asked: CORS is a rule for pages in browsers, not a lock.',
};

interface Result {
  readonly preflight: number | null;
  readonly status: number | null;
  readonly gets: boolean;
}

function outcomeOf(application: Application): Outcome {
  const { shop, other } = recording.runs[application];
  return OUTCOMES[[shop, other].filter((caller) => caller.gets).length];
}

@Component({
  selector: 'app-let-the-browser-in',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './let-the-browser-in.html',
  styleUrls: ['../../lesson/lesson.css', './let-the-browser-in.css'],
})
export class LetTheBrowserIn {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly applications = APPLICATIONS;
  protected readonly outcomes = OUTCOMES;

  protected readonly application = signal<Application>('none');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  protected readonly code = computed(() => CODE[this.application()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.application()]);

  /** The two pages and the script, with what each sent once the lesson is run. */
  protected readonly callers = computed(() => {
    const run = this.predicted() === null ? null : recording.runs[this.application()];
    return [
      { where: `Page on ${recording.shop}`, page: true, result: run?.shop },
      { where: `Page on ${recording.other}`, page: true, result: run?.other },
      { where: 'A script, no browser', page: false, result: run?.script },
    ].map(({ where, page, result }: { where: string; page: boolean; result?: Result }) => ({
      where,
      page,
      gets: result?.gets ?? null,
      lines: result
        ? [
            ...(result.preflight ? [`Asks first: ${result.preflight}`] : []),
            `GET: ${result.status ?? 'not sent'}`,
            result.gets ? 'Gets the orders' : 'No orders',
          ]
        : ['?'],
    }));
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.application());
    const fact = FACTS[outcome];
    return predicted === outcome
      ? `Right: ${fact}.`
      : `You said “${predicted}”. ${fact.charAt(0).toUpperCase()}${fact.slice(1)}.`;
  });

  protected choose(application: Application): void {
    this.application.set(application);
    this.guess.set(null);
    this.predicted.set(null);
  }

  protected replay(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.predicted.set(guess);
    this.progress.complete(this.slug());
  }
}
