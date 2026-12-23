import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Hold = keyof typeof recording.runs;
type Act = keyof (typeof recording.runs)[Hold];
type Outcome = 'it waits' | 'it goes on';

const HOLDS: readonly SettingOption<Hold>[] = [
  { value: 'UPDATE', label: 'has changed the author’s name' },
  { value: 'FOR_UPDATE', label: 'has selected the author for update' },
  { value: 'PESSIMISTIC_WRITE', label: 'has loaded it with PESSIMISTIC_WRITE' },
];

/** The rows of the table, in a few words. */
const ROWS: Record<Hold, string> = {
  UPDATE: 'renamed it',
  FOR_UPDATE: 'for update',
  PESSIMISTIC_WRITE: 'JPA lock',
};

const ACTS: readonly SettingOption<Act>[] = [
  { value: 'READ', label: 'reads the author' },
  { value: 'UPDATE', label: 'changes the author’s name' },
  { value: 'INSERT_BOOK', label: 'adds a book by the author' },
];

const READ =
  'A plain select takes no row lock and reads the last committed version, so it never waits for a writer.';
const WRITE =
  'Two writers of one row go one at a time: the second waits until the first transaction has ended.';
const WEAK =
  'A new book must be sure its author stays, so the foreign key check takes a small lock on the author’s row. A change that touches no key leaves room for it.';

const EXPLANATIONS: Record<Hold, Record<Act, string>> = {
  UPDATE: { READ, UPDATE: WRITE, INSERT_BOOK: WEAK },
  FOR_UPDATE: {
    READ,
    UPDATE: WRITE,
    INSERT_BOOK:
      'FOR UPDATE is the strongest row lock: it says the row may go away or change its key. So even the foreign key check of a new book must wait, although the first transaction never touched the book table.',
  },
  PESSIMISTIC_WRITE: {
    READ,
    UPDATE: WRITE,
    INSERT_BOOK: `On PostgreSQL, JPA’s PESSIMISTIC_WRITE is not FOR UPDATE: Hibernate asks for FOR NO KEY UPDATE. ${WEAK}`,
  },
};

const HOLD_MARKS: Record<Hold, string> = {
  UPDATE: `case UPDATE -> jdbc.sql("update author set name = 'Ann' where id = 1").update();`,
  FOR_UPDATE: 'case FOR_UPDATE -> jdbc.sql("select name from author where id = 1 for update")',
  PESSIMISTIC_WRITE: 'case PESSIMISTIC_WRITE -> authors.findWithLockById(1).orElseThrow();',
};

const outcome = (hold: Hold, act: Act): Outcome =>
  recording.runs[hold][act].waitsFor ? 'it waits' : 'it goes on';

interface Result {
  readonly guess: Outcome;
  readonly outcome: Outcome;
  readonly explanation: string;
}

@Component({
  selector: 'app-who-waits-for-whom',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './who-waits-for-whom.html',
  styleUrls: ['../../lesson/lesson.css', './who-waits-for-whom.css'],
})
export class WhoWaitsForWhom {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices: readonly Outcome[] = ['it waits', 'it goes on'];
  protected readonly holds = HOLDS;
  protected readonly acts = ACTS;
  protected readonly springBoot = recording.springBoot;
  protected readonly firstCode = recording.first;
  protected readonly secondCode = recording.second;
  protected readonly repositoryCode = recording.repository;
  protected readonly schema = recording.schema;
  protected readonly authorCode = recording.author;
  protected readonly lockedAuthorCode = recording.lockedAuthor;
  protected readonly newBookCode = recording.newBook;
  protected readonly runnerCode = recording.runner;

  protected readonly hold = signal<Hold>('UPDATE');
  protected readonly act = signal<Act>('INSERT_BOOK');
  protected readonly guess = signal<Outcome | null>(null);
  protected readonly result = signal<Result | null>(null);
  /** The pairs run so far, which stay in the table. */
  private readonly known = signal<ReadonlySet<string>>(new Set());

  protected readonly holdMark = computed(() => HOLD_MARKS[this.hold()]);
  protected readonly actMark = computed(() => `case ${this.act()} ->`);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(
    () => this.result() && recording.runs[this.hold()][this.act()],
  );
  protected readonly table = computed(() =>
    HOLDS.map((hold) => ({
      hold,
      title: ROWS[hold.value],
      cells: ACTS.map((act) => ({
        act: act.value,
        outcome: this.known().has(`${hold.value} ${act.value}`)
          ? outcome(hold.value, act.value)
          : undefined,
        chosen: hold.value === this.hold() && act.value === this.act(),
      })),
    })),
  );

  protected chooseHold(hold: Hold): void {
    this.hold.set(hold);
    this.forget();
  }

  protected chooseAct(act: Act): void {
    this.act.set(act);
    this.forget();
  }

  private forget(): void {
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const hold = this.hold();
    const act = this.act();
    this.known.update((known) => new Set(known).add(`${hold} ${act}`));
    this.result.set({
      guess,
      outcome: outcome(hold, act),
      explanation: EXPLANATIONS[hold][act],
    });
    this.progress.complete(this.slug());
  }
}
