import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Level = keyof typeof recording.runs;
type Moment = keyof (typeof recording.runs)[Level];
type Run = (typeof recording.runs)[Level][Moment];

const LEVELS: readonly SettingOption<Level>[] = [
  { value: 'readUncommitted', label: 'READ_UNCOMMITTED' },
  { value: 'byDefault', label: 'DEFAULT', note: 'read committed here' },
  { value: 'repeatableRead', label: 'REPEATABLE_READ' },
];

const MOMENTS: readonly SettingOption<Moment>[] = [
  { value: 'BEFORE_FIRST_READ', label: 'and commits before your first query' },
  { value: 'BETWEEN_READS', label: 'and commits between your queries' },
  { value: 'NOT_COMMITTED', label: 'between your queries, and commits after you' },
];

const PG = ' PostgreSQL has no dirty reads, even when you ask for READ_UNCOMMITTED.';

function explanation(level: Level, moment: Moment): string {
  switch (moment) {
    case 'BEFORE_FIRST_READ':
      return 'The other transaction committed before your first query, so every level reads it. It does not matter that your method had already been entered.';
    case 'BETWEEN_READS':
      return level === 'repeatableRead'
        ? 'Your first query took a snapshot, and every later query reads from it. The other transaction committed, and for you it has not happened.'
        : 'Each statement sees what was committed when it started. The second one started after the commit: one row, one transaction, two answers.';
    case 'NOT_COMMITTED':
      return (
        'Both queries read the last committed price. What is not committed belongs to the transaction that wrote it.' +
        (level === 'readUncommitted' ? PG : '')
      );
  }
}

const MARKS: Record<Level, string> = {
  readUncommitted: '@Transactional(isolation = Isolation.READ_UNCOMMITTED)',
  byDefault: '@Transactional // isolation = DEFAULT: whatever the database does',
  repeatableRead: '@Transactional(isolation = Isolation.REPEATABLE_READ)',
};

const reads = ({ reads }: Run) => `${reads.first}, then ${reads.second}`;

/**
 * The run as a table: after each step, the price any new transaction would find, and what your
 * query read. Only the other's commit moves the committed price.
 */
function timeline({ steps, reads, stored }: Run) {
  const read = [reads.first, reads.second];
  let committed = 10;
  return steps.map(({ who, text }) => {
    if (who === 'other' && text === 'commit') committed = stored;
    const query = who === 'you' && text.startsWith('select');
    return { who, text, committed, read: query ? read.shift() : undefined };
  });
}

interface Result {
  readonly guess: string;
  readonly reads: string;
  readonly explanation: string;
}

@Component({
  selector: 'app-what-can-another-transaction-see',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './what-can-another-transaction-see.html',
  styleUrls: ['../../lesson/lesson.css', './what-can-another-transaction-see.css'],
})
export class WhatCanAnotherTransactionSee {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = ['10, then 10', '10, then 12', '12, then 12'];
  protected readonly levels = LEVELS;
  protected readonly moments = MOMENTS;
  protected readonly springBoot = recording.springBoot;
  protected readonly otherCode = recording.other;
  protected readonly schema = recording.schema;
  protected readonly tillCode = recording.till;
  protected readonly reportCode = recording.report;
  protected readonly runnerCode = recording.runner;

  protected readonly level = signal<Level>('byDefault');
  protected readonly moment = signal<Moment>('BETWEEN_READS');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly code = computed(() => recording[this.level()]);
  protected readonly mark = computed(() => MARKS[this.level()]);
  // What the run showed, or nothing before it.
  protected readonly rows = computed(() =>
    this.result() ? timeline(recording.runs[this.level()][this.moment()]) : [],
  );

  protected chooseLevel(level: Level): void {
    this.level.set(level);
    this.forget();
  }

  protected chooseMoment(moment: Moment): void {
    this.moment.set(moment);
    this.forget();
  }

  private forget(): void {
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const level = this.level();
    const moment = this.moment();
    this.result.set({
      guess,
      reads: reads(recording.runs[level][moment]),
      explanation: explanation(level, moment),
    });
    this.progress.complete(this.slug());
  }
}
