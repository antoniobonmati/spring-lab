import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Sent = keyof typeof recording.runs;
type State = 'unknown' | 'passed' | 'stopped' | 'not-reached';

const REQUESTS: readonly SettingOption<Sent>[] = [
  { value: 'noPassword', label: 'GET /products, no password' },
  { value: 'wrongPassword', label: 'GET /products, a wrong password' },
  { value: 'rightPassword', label: 'GET /products, the right password' },
  { value: 'closed', label: 'GET /orders, no password' },
];

/** The question a filter asks, for those that matter to these requests. */
const ASKS: Record<string, string> = {
  SecurityContextHolderFilter: 'did this browser sign in before?',
  HeaderWriterFilter: 'adds safe headers to the answer',
  CsrfFilter: 'a change needs a token; a GET does not',
  BasicAuthenticationFilter: 'a name and password? check them',
  AnonymousAuthenticationFilter: 'still nobody? call them anonymous',
  ExceptionTranslationFilter: 'turns a later refusal into 401 or 403',
  AuthorizationFilter: 'your rules: may this one have this address?',
};

const EXPLANATIONS: Record<Sent, string> = {
  noPassword:
    'There is no name and password to check, so BasicAuthenticationFilter steps aside. The request reaches the rules as anonymous, and /products is open.',
  wrongPassword:
    'permitAll() is a rule of the last filter, and the request never got there. BasicAuthenticationFilter saw a password, checked it, found it wrong and answered 401 itself. Open means nobody has to sign in, not that a bad sign-in is ignored.',
  rightPassword:
    'The password is checked although the address is open: the request arrives at the rules as ana, not as anonymous, and your method can ask who is there.',
  closed:
    'There is nothing to check, so nothing refuses on the way. The rules, last, find an anonymous visitor at a closed address. ExceptionTranslationFilter, which wraps them, turns that into 401.',
};

@Component({
  selector: 'app-the-filter-chain-step-by-step',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './the-filter-chain-step-by-step.html',
  styleUrls: ['../../lesson/lesson.css', './the-filter-chain-step-by-step.css'],
})
export class TheFilterChainStepByStep {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly requests = REQUESTS;
  protected readonly statuses = [200, 401] as const;

  protected readonly sent = signal<Sent>('wrongPassword');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly explanation = computed(() => EXPLANATIONS[this.sent()]);
  protected readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.sent()],
  );

  protected readonly chain = computed(() => {
    const run = this.run();
    return recording.filters.map((name, index) => {
      // The last filter the request entered is the one that refused it, if anything did.
      const state: State = !run
        ? 'unknown'
        : index >= run.reached
          ? 'not-reached'
          : index === run.reached - 1 && run.status !== 200
            ? 'stopped'
            : 'passed';
      return { name, asks: ASKS[name], state };
    });
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    const run = this.run();
    if (predicted === null || !run) return '';
    return predicted === run.status
      ? `Right: it is ${run.status}.`
      : `You said ${predicted}. It is ${run.status}.`;
  });

  protected choose(sent: Sent): void {
    this.sent.set(sent);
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
