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

const RIGHT = 'It passes';
const GUESSES = [
  'It fails: nobody answers',
  RIGHT,
  'It waits for you to start the program',
] as const;
type Guess = (typeof GUESSES)[number];

type Method = 'works' | 'broken';
type Checks = 'status' | 'title';

const METHODS: readonly SettingOption<Method>[] = [
  { value: 'works', label: 'Looks up the number' },
  { value: 'broken', label: 'Looks up the number as text', note: 'a mistake' },
];

const CHECKS: readonly SettingOption<Checks>[] = [
  { value: 'status', label: 'The status' },
  { value: 'title', label: 'The status and the title' },
];

@Component({
  selector: 'app-test-an-endpoint',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting, TestRun],
  templateUrl: './test-an-endpoint.html',
  styleUrls: ['../../lesson/lesson.css', './test-an-endpoint.css'],
})
export class TestAnEndpoint {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly methods = METHODS;
  protected readonly checkOptions = CHECKS;
  protected readonly recording = recording;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly method = signal<Method>('works');
  protected readonly checks = signal<Checks>('status');

  protected readonly results = computed(() => [
    recording.runs.find((run) => run.method === this.method() && run.checks === this.checks())!
      .result,
  ]);
  protected readonly controller = computed(() => recording[this.method()]);
  protected readonly testClass = computed(() => recording[this.checks()]);

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.method.set('works');
    this.checks.set('status');
    this.progress.complete(this.slug());
  }
}
