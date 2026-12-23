import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'The variable’s key';
const GUESSES = ['change-me, from the file', RIGHT, 'Neither: it does not start'] as const;
type Guess = (typeof GUESSES)[number];

type Line = 'line' | 'none';

const LINES: readonly SettingOption<Line>[] = [
  { value: 'line', label: `Has ${recording.line}` },
  { value: 'none', label: 'Has no line for the key' },
];

/** The variable the question is about. */
const ASKED = 'SHOP_PAYMENTKEY';

/** A start with no variable is recorded with an empty name. */
const valueOf = (variable: string) => variable || 'none';

const VARIABLES: readonly SettingOption<string>[] = recording.starts
  .filter(({ line }) => line)
  .map(({ variable }) => ({ value: valueOf(variable), label: variable || 'No variable' }));

@Component({
  selector: 'app-where-secrets-do-not-go',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './where-secrets-do-not-go.html',
  styleUrls: ['../../lesson/lesson.css', './where-secrets-do-not-go.css'],
})
export class WhereSecretsDoNotGo {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly lines = LINES;
  protected readonly variables = VARIABLES;
  protected readonly lineCode = recording.line;
  protected readonly value = recording.value;
  protected readonly settingsCode = recording.settings;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionCode = recording.solution;
  protected readonly solutionApplicationCode = recording.solutionApplication;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly line = signal<Line>('line');
  protected readonly variable = signal(ASKED);

  private readonly chosen = computed(() =>
    recording.starts.find(
      ({ line, variable }) =>
        line === (this.line() === 'line') && valueOf(variable) === this.variable(),
    )!,
  );
  protected readonly variableName = computed(() => this.chosen().variable);
  protected readonly start = computed(() => (this.answered() ? this.chosen() : null));
  /** Where the key the program holds came from; nowhere when nothing started. */
  protected readonly used = computed(() => {
    const answer = this.start()?.answer;
    if (!answer) return null;
    return answer === 'Ready to take payments' ? 'server' : 'file';
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.line.set('line');
    this.variable.set(ASKED);
    this.progress.complete(this.slug());
  }
}
