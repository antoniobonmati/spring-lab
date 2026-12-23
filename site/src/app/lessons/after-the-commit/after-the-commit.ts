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
  { value: 'save', label: 'notifications.save(…)' },
  { value: 'jdbc', label: 'an insert with JdbcClient' },
  { value: 'newTransaction', label: 'save(…) in REQUIRES_NEW' },
];

const EXPLANATIONS: Record<Way, string> = {
  save: 'The transaction is over, but its persistence context and its connection are still there. save() joined it: it took an id and held the insert back for a commit that had already happened. No error, and no row.',
  jdbc: 'After the commit the connection was back in auto-commit, so the plain insert was committed by itself. It works because of the state the connection was left in.',
  newTransaction:
    'REQUIRES_NEW began a real transaction, on a second connection. Its commit sent the insert and made it last.',
};

const MARKS: Record<Way, string> = {
  save: 'notifications.save(new Notification(placed.item() + " is on its way"));',
  jdbc: '.update();',
  newTransaction: '@Transactional(propagation = Propagation.REQUIRES_NEW)',
};

/** What happened, one line each, and whether the statement committed by itself. */
function steps(run: (typeof recording.runs)[Way]) {
  return run.steps.map(({ kind, text, autoCommit }) => ({
    kind,
    text:
      kind === 'commit' ? 'COMMIT' : kind === 'listener' ? `the listener: ${text}` : String(text),
    autoCommit: kind === 'execute' && autoCommit,
  }));
}

interface Result {
  readonly guess: number;
  readonly rows: number;
  readonly explanation: string;
}

@Component({
  selector: 'app-after-the-commit',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './after-the-commit.html',
  styleUrls: ['../../lesson/lesson.css', './after-the-commit.css'],
})
export class AfterTheCommit {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = [0, 1];
  protected readonly ways = WAYS;
  protected readonly springBoot = recording.springBoot;
  protected readonly ordersCode = recording.orders;
  protected readonly placedCode = recording.placed;
  protected readonly purchaseCode = recording.purchase;
  protected readonly notificationCode = recording.notification;
  protected readonly purchasesCode = recording.purchases;
  protected readonly notificationsCode = recording.notifications;
  protected readonly newTransactionCode = recording.newTransaction;
  protected readonly runnerCode = recording.runner;

  protected readonly way = signal<Way>('save');
  protected readonly guess = signal<number | null>(null);
  protected readonly result = signal<Result | null>(null);

  protected readonly listenerCode = computed(() => recording[this.way()]);
  protected readonly mark = computed(() => MARKS[this.way()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.way()]);
  protected readonly steps = computed(() => {
    const seen = this.seen();
    return seen ? steps(seen) : [];
  });
  protected readonly neverSent = computed(
    () => this.seen() && !this.steps().some((s) => s.text.startsWith('insert into notification')),
  );

  protected choose(way: Way): void {
    this.way.set(way);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.result.set({
      guess,
      rows: recording.runs[this.way()].notifications,
      explanation: EXPLANATIONS[this.way()],
    });
    this.progress.complete(this.slug());
  }
}
