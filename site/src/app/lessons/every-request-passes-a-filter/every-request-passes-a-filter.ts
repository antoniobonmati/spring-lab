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
  { value: 'starter', label: 'only the security starter' },
  { value: 'open', label: 'rules that open the products' },
  { value: 'errors', label: 'rules that open the error page too' },
];

const CODE: Record<Application, { readonly code: string; readonly mark: string }> = {
  starter: { code: recording.dependency, mark: 'spring-boot-starter-security' },
  open: { code: recording.open, mark: '.anyRequest().authenticated()' },
  errors: { code: recording.errors, mark: 'DispatcherType.ERROR' },
};

const EXPLANATIONS: Record<Application, string> = {
  starter:
    'With the starter and none of your code, every request needs a sign-in. The filters refuse it before any method is looked for, so even an address that does not exist answers 401.',
  open: 'Your method ran and threw 404. To write that answer, the request goes to /error, through the filters a second time. No rule opens /error, so the last line refuses it, and the client gets 401.',
  errors:
    'Now the second pass, to write an error, is let through, and the 404 gets out. An address that no rule opens is still refused: /nowhere answers 401.',
};

/** The product that does not exist: the request the question is about. */
const MISSING = 1;
/** What its method throws: the status that gets out once nothing hides it. */
const MISSING_STATUS = recording.runs.errors[MISSING].status;

@Component({
  selector: 'app-every-request-passes-a-filter',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './every-request-passes-a-filter.html',
  styleUrls: ['../../lesson/lesson.css', './every-request-passes-a-filter.css'],
})
export class EveryRequestPassesAFilter {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly applications = APPLICATIONS;
  protected readonly statuses = [401, 403, 404] as const;

  protected readonly application = signal<Application>('starter');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly code = computed(() => CODE[this.application()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.application()]);

  /** The three requests. After the run, each step a request reached. */
  protected readonly requests = computed(() => {
    const shown = this.predicted() !== null;
    return recording.runs[this.application()].map(({ path, ran, errorPage, status }) => {
      const steps = [
        { name: 'Filters', passed: ran, text: ran ? 'passed' : 'stopped' },
        {
          name: 'Your method',
          passed: ran,
          text: !ran ? 'not called' : status === 200 ? 'ran' : `ran, and threw ${MISSING_STATUS}`,
        },
      ];
      if (ran && status !== 200) {
        steps.push({
          name: 'Error page /error',
          passed: errorPage,
          text: errorPage ? 'let through' : 'stopped by the filters',
        });
      }
      return { path, steps: shown ? steps : [], status: shown ? status : '?' };
    });
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (predicted === null) return '';
    const { status } = recording.runs[this.application()][MISSING];
    return predicted === status
      ? `Right: it answers ${status}.`
      : `You said ${predicted}. It answers ${status}.`;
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
