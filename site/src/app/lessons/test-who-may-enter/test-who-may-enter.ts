import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { TestRun } from '../../lesson/test-run';
import { Progress } from '../../progress';
import recording from './recording.json';

type Rules = keyof typeof recording.runs;

const RULES: readonly SettingOption<Rules>[] = [
  { value: 'kept', label: 'with the admin line' },
  { value: 'removed', label: 'the line deleted' },
];

const RIGHT = 'It still passes';
const GUESSES = ['It fails: Ben gets 204', 'It fails: Ben gets 401', RIGHT] as const;
type Guess = (typeof GUESSES)[number];

const GATES = ['CSRF token sent?', 'Is Ben an admin?', 'Your method'];

/** What Ben's request found at each gate, as far as it got. */
function path(stoppedAt: string, status: number, rules: Rules): readonly string[] {
  if (stoppedAt === 'csrf') return [`no: ${status}`, 'not asked', 'not reached'];
  if (stoppedAt === 'rule') return ['yes', `no: ${status}`, 'not reached'];
  return ['yes', rules === 'removed' ? 'no rule asks' : 'yes', `runs: ${status}`];
}

const EXPLANATIONS: Record<Rules, string> = {
  removed:
    'The first test passes for the wrong reason. A DELETE needs a CSRF token, and that test sends none, so Spring Security refuses it before it asks who Ben is. With .with(csrf()) the request reaches your rules, and the test fails as it should: Ben has just deleted a book.',
  kept: 'With the line in place both tests pass, and you cannot tell them apart. Only the one with the token got as far as your rule.',
};

@Component({
  selector: 'app-test-who-may-enter',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting, TestRun],
  templateUrl: './test-who-may-enter.html',
  styleUrls: ['../../lesson/lesson.css', './test-who-may-enter.css'],
})
export class TestWhoMayEnter {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ruleSets = RULES;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly rules = signal<Rules>('removed');

  /** Before the run only the first test is there: the second one is part of the answer. */
  private readonly requests = computed(() =>
    recording.runs[this.rules()].slice(0, this.answered() ? 2 : 1),
  );
  protected readonly results = computed(() => this.requests().map(({ result }) => result));
  protected readonly gates = computed(() => {
    const paths = this.requests().map(({ stoppedAt, status }) =>
      this.answered() ? path(stoppedAt, status, this.rules()) : ['?', '?', '?'],
    );
    return GATES.map((gate, row) => ({ gate, cells: paths.map((steps) => steps[row]) }));
  });
  protected readonly ruleClass = computed(() => recording[`${this.rules()}Rules`]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.rules()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? 'Right: it still passes.'
      : `You said “${this.answered()}”. It still passes.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.rules.set('removed');
    this.progress.complete(this.slug());
  }
}
