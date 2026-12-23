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

const RIGHT = 'Both pass';
const GUESSES = [RIGHT, 'One fails', 'Both fail'] as const;
type Guess = (typeof GUESSES)[number];

type Code = keyof typeof recording.late;
type Tests = 'two' | 'three';

const CODES: readonly SettingOption<Code>[] = [
  { value: '>=', label: 'days >= 14' },
  { value: '>', label: 'days > 14' },
];

const TESTS: readonly SettingOption<Tests>[] = [
  { value: 'two', label: '3 and 20 days' },
  { value: 'three', label: '3, 14 and 20 days' },
];

/** The days each set of tests asks about. */
const ASKED: Record<Tests, readonly number[]> = { two: [3, 20], three: [3, 14, 20] };

const DAYS = Array.from({ length: 20 }, (_, index) => index + 1);

@Component({
  selector: 'app-test-a-plain-class',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting, TestRun],
  templateUrl: './test-a-plain-class.html',
  styleUrls: ['../../lesson/lesson.css', './test-a-plain-class.css'],
})
export class TestAPlainClass {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly codes = CODES;
  protected readonly testSets = TESTS;
  protected readonly recording = recording;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly code = signal<Code>('>=');
  protected readonly tests = signal<Tests>('two');

  protected readonly days = computed(() =>
    DAYS.map((day) => ({
      day,
      late: recording.late[this.code()].includes(day),
      asked: ASKED[this.tests()].includes(day),
    })),
  );
  protected readonly results = computed(
    () =>
      recording.runs.find(
        (run) => run.code === this.code() && run.tests === ASKED[this.tests()].length,
      )!.results,
  );
  protected readonly loan = computed(() =>
    this.code() === '>' ? recording.exclusive : recording.inclusive,
  );
  protected readonly testClass = computed(() => recording[this.tests()]);

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.code.set('>=');
    this.tests.set('two');
    this.progress.complete(this.slug());
  }
}
