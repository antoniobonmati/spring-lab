import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Add = keyof typeof recording.runs;
type Saved = 'both rows' | 'only the order' | 'nothing';

const ADDS: readonly SettingOption<Add>[] = [
  { value: 'plain', label: 'not annotated' },
  { value: 'required', label: '@Transactional', note: 'REQUIRED' },
  { value: 'requiresNew', label: 'REQUIRES_NEW' },
  { value: 'nested', label: 'NESTED' },
];

const EXPLANATIONS: Record<Add, string> = {
  plain:
    'add() had no transaction of its own, so its insert was simply part of place(). Your catch dealt with the exception and place() returned: both rows were committed, including what the failed add() had written.',
  required:
    'add() joined your transaction. When the exception passed out of it, Spring could not roll back half a transaction, so it marked the whole one. Your catch came too late: the commit became a rollback.',
  requiresNew:
    'add() ran in a transaction of its own, on a second connection, while the first one waited. It rolled back alone, and the order was committed.',
  nested:
    'NESTED set a savepoint on the same connection. The failure rolled back to it, which undid only what add() had done, and the order was committed.',
};

const MARKS: Record<Add, string> = {
  plain: '',
  required: '@Transactional // propagation = REQUIRED, the default',
  requiresNew: '@Transactional(propagation = Propagation.REQUIRES_NEW)',
  nested: '@Transactional(propagation = Propagation.NESTED)',
};

/** One step, on the first connection or the second, as one line Spring logged told it. */
interface Step {
  readonly connection: 1 | 2;
  readonly kind: 'begin' | 'sql' | 'mark' | 'catch' | 'note' | 'commit' | 'rollback';
  readonly text: string;
}

// The log lines that are a step each. The others only say where the next statement goes.
const STEPS: readonly (readonly [RegExp, Step['kind'], (match: string) => string])[] = [
  [/^Creating new transaction with name \[(.+)\]:/, 'begin', (name) => `begin ${name}`],
  [/^Creating nested transaction/, 'note', () => 'savepoint'],
  [/^Executing prepared SQL statement \[(.+)\]$/, 'sql', (sql) => sql],
  [/^Participating in existing/, 'note', () => 'add() joins this transaction'],
  [/^Participating transaction failed/, 'mark', () => 'marked rollback-only'],
  [/^Rolling back transaction to savepoint/, 'note', () => 'roll back to the savepoint'],
  [/^(no points.*)$/, 'catch', (line) => `your catch: ${line}`],
  [/^Global transaction is marked/, 'mark', () => 'commit asked for, and refused: it is marked'],
  [/^Initiating transaction commit/, 'commit', () => 'commit'],
  [/^Initiating transaction rollback/, 'rollback', () => 'rollback'],
];

function steps(log: readonly string[]): Step[] {
  const found: Step[] = [];
  let connection: 1 | 2 = 1;
  for (const line of log) {
    const suspended = /^Suspending current transaction, creating new .*\[(.+)\]$/.exec(line);
    if (suspended) {
      connection = 2;
      found.push({ connection, kind: 'begin', text: `begin ${suspended[1]}` });
    } else if (line.startsWith('Resuming')) {
      connection = 1;
    }
    for (const [pattern, kind, text] of STEPS) {
      const match = pattern.exec(line);
      if (match) found.push({ connection, kind, text: text(match[1] ?? '') });
    }
  }
  return found;
}

function saved(run: { orders: number; points: number }): Saved {
  if (run.orders && run.points) return 'both rows';
  return run.orders ? 'only the order' : 'nothing';
}

interface Result {
  readonly guess: Saved;
  readonly saved: Saved;
  readonly explanation: string;
}

@Component({
  selector: 'app-a-transaction-inside-another',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './a-transaction-inside-another.html',
  styleUrls: ['../../lesson/lesson.css', './a-transaction-inside-another.css'],
})
export class ATransactionInsideAnother {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices: readonly Saved[] = ['both rows', 'only the order', 'nothing'];
  protected readonly adds = ADDS;
  protected readonly springBoot = recording.springBoot;
  protected readonly ordersCode = recording.orders;
  protected readonly pointsCode = recording.points;
  protected readonly nestedCode = recording.nested;
  protected readonly runnerCode = recording.runner;
  protected readonly schema = recording.schema;

  protected readonly add = signal<Add>('required');
  protected readonly guess = signal<Saved | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly addCode = computed(() => recording[this.add()]);
  protected readonly addMark = computed(() => MARKS[this.add()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.add()]);
  protected readonly steps = computed(() => steps(this.seen()?.log ?? []));
  protected readonly log = computed(() => this.seen()?.log.join('\n'));

  protected choose(add: Add): void {
    this.add.set(add);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      saved: saved(recording.runs[this.add()]),
      explanation: EXPLANATIONS[this.add()],
    });
    this.progress.complete(this.slug());
  }
}
