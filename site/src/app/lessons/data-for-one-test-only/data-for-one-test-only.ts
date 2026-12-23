import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DbTable } from '../../lesson/db-table';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { TestRun } from '../../lesson/test-run';
import { Progress } from '../../progress';
import recording from './recording.json';

type Way = keyof typeof recording.runs;
type Order = 'addingFirst' | 'countingFirst';

const WAYS: readonly SettingOption<Way>[] = [
  { value: 'nothing', label: 'does nothing' },
  { value: 'rolledBack', label: 'rolls back, and calls the repository' },
  { value: 'request', label: 'rolls back, and sends a real request' },
  { value: 'deleted', label: 'empties the table before each test' },
];

const ORDERS: readonly SettingOption<Order>[] = [
  { value: 'addingFirst', label: 'the test that adds' },
  { value: 'countingFirst', label: 'the test that counts' },
];

const RIGHT = 'It fails: the book is still there';
const GUESSES = [
  'It passes: the book was rolled back',
  RIGHT,
  'It fails: the server cannot save during a test',
] as const;
type Guess = (typeof GUESSES)[number];

const EXPLANATIONS: Record<Way, string> = {
  nothing:
    'Nothing cleans up, so whether startsEmpty passes depends on who ran before it. Change the order and it passes, with the same code.',
  rolledBack:
    'Here the test calls the repository itself: one thread, one transaction. When the test ends, Spring undoes that transaction, and the book with it.',
  request:
    'The rollback undoes the test’s own transaction. The server handled your request on another thread, in another transaction, and that one committed. The rollback never saw the book.',
  deleted:
    'The table is emptied before every test, so it does not matter who ran first or what was left behind. The last test leaves its book, and the next one removes it.',
};

@Component({
  selector: 'app-data-for-one-test-only',
  imports: [BuildIt, CodeBehind, CodeSample, DbTable, DeepDive, Experiment, Setting, TestRun],
  templateUrl: './data-for-one-test-only.html',
  styleUrls: ['../../lesson/lesson.css', './data-for-one-test-only.css'],
})
export class DataForOneTestOnly {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly ways = WAYS;
  protected readonly orders = ORDERS;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly way = signal<Way>('request');
  protected readonly order = signal<Order>('addingFirst');

  /** The two tests in the order they ran. */
  private readonly steps = computed(() => {
    const run = recording.runs[this.way()];
    return this.order() === 'addingFirst'
      ? [run.addingFirst, run.countingSecond]
      : [run.countingFirst, run.addingSecond];
  });
  protected readonly results = computed(() => this.steps().map(({ result }) => result));
  protected readonly tables = computed(() =>
    this.steps().map(({ result, rows }) => ({
      test: result.test,
      rows: this.answered() ? rows.map((title) => ({ cells: [title] })) : null,
    })),
  );
  protected readonly testClass = computed(() => recording[`${this.way()}Test`]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.way()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? 'Right, it fails: the book is still there.'
      : `You said “${this.answered()}”. It fails: the book is still there.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.way.set('request');
    this.order.set('addingFirst');
    this.progress.complete(this.slug());
  }
}
