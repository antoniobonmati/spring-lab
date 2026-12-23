import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Way = keyof typeof recording.runs;

const WAYS: readonly SettingOption<Way>[] = [
  { value: 'direct', label: 'audit(item)', note: 'on this' },
  { value: 'self', label: 'self.audit(item)', note: 'on the injected bean' },
];

const EXPLANATIONS: Record<Way, string> = {
  direct:
    'A call on this goes from your object to your object. The transaction is added by a proxy that stands in front of it, and the call never passes there. REQUIRES_NEW was not ignored by a rule: nobody read it. The audit line joined the order’s transaction and was rolled back with it.',
  self: 'self is the proxy, so this call passes in front of your object. The proxy suspends the order’s transaction, commits the audit line in a new one, and resumes. The rollback comes too late for it.',
};

const MARKS: Record<Way, string> = { direct: 'audit(item);', self: 'self.audit(item);' };

/** A transaction as Spring logged it: its statements, inner transactions and how it ended. */
interface Transaction {
  readonly name: string;
  readonly items: (string | Transaction)[];
  outcome: string;
}

const short = (sql: string) => sql.replace(/^Executing prepared SQL statement \[(.*)\]$/, '$1');

/** Reads the log lines: each new transaction holds what follows until it commits or rolls back. */
function transactions(log: readonly string[]): readonly Transaction[] {
  const top: Transaction = { name: '', items: [], outcome: '' };
  const open: Transaction[] = [top];
  for (const line of log) {
    const current = open[open.length - 1];
    const name = /transaction with name \[([^\]]+)\]/.exec(line)?.[1];
    const outcome = /^Initiating transaction (\w+)/.exec(line)?.[1];
    if (name) {
      const inner: Transaction = { name, items: [], outcome: '' };
      current.items.push(inner);
      open.push(inner);
    } else if (outcome) {
      current.outcome = outcome;
      open.pop();
    } else if (line.startsWith('Executing')) {
      current.items.push(short(line));
    }
  }
  return top.items.filter((item) => typeof item !== 'string');
}

interface Result {
  readonly guess: number;
  readonly rows: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-the-call-that-skips-the-transaction',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './the-call-that-skips-the-transaction.html',
  styleUrls: ['../../lesson/lesson.css', './the-call-that-skips-the-transaction.css'],
})
export class TheCallThatSkipsTheTransaction {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1, 2];
  protected readonly ways = WAYS;
  protected readonly springBoot = recording.springBoot;
  protected readonly selfCode = recording.self;
  protected readonly runnerCode = recording.runner;
  protected readonly schema = recording.schema;

  protected readonly way = signal<Way>('direct');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly code = computed(() => recording[this.way()]);
  protected readonly mark = computed(() => MARKS[this.way()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.way()]);
  protected readonly transactions = computed(() => transactions(this.seen()?.log ?? []));
  protected readonly log = computed(() => this.seen()?.log.join('\n'));

  protected isStatement(item: string | Transaction): item is string {
    return typeof item === 'string';
  }

  protected choose(way: Way): void {
    this.way.set(way);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const { orders, audit } = recording.runs[this.way()];
    this.result.set({ guess, rows: orders + audit, explanation: EXPLANATIONS[this.way()] });
    this.progress.complete(this.slug());
  }
}
