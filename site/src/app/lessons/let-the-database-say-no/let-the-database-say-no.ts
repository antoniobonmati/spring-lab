import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Version = keyof typeof recording.runs;

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'check', label: 'checks, then saves' },
  { value: 'transaction', label: 'does both in one @Transactional method' },
  { value: 'unique', label: 'also has a UNIQUE column' },
  { value: 'handled', label: 'has UNIQUE, and handles the refusal' },
];

// What makes each version different, and the piece of it to look at.
const CODE: Record<Version, { readonly code: string; readonly mark: string }> = {
  check: { code: recording.checkThenSave, mark: 'if (found > 0) {' },
  transaction: { code: recording.inOneTransaction, mark: '@Transactional' },
  unique: { code: recording.v2.sql, mark: 'unique (email)' },
  handled: {
    code: recording.takenEmail,
    mark: 'DuplicateKeyException.class',
  },
};

const EXPLANATIONS: Record<Version, string> = {
  check:
    'Both asked before either had saved, so both heard that the email was free, and both saved. The check is true when it is made and out of date a moment later.',
  transaction:
    'A transaction makes your two statements succeed or fail together. With the default settings it does not stop another request from asking the same question in between: neither can see a row that the other has not saved yet.',
  unique:
    'Both still heard that the email was free. But the database refused the second row, because it sees every insert. The second visitor got a 500, as if your server had broken.',
  handled:
    'The rule stays in the database, and the handler turns its refusal into 409 Conflict: a clear answer the client can act on.',
};

const ANSWERS: Record<number, string> = {
  201: '201 Created',
  409: '409 Conflict',
  500: '500 Internal Server Error',
};

const accounts = (count: number) => `${count} ${count === 1 ? 'account' : 'accounts'}`;

@Component({
  selector: 'app-let-the-database-say-no',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './let-the-database-say-no.html',
  styleUrls: ['../../lesson/lesson.css', './let-the-database-say-no.css'],
})
export class LetTheDatabaseSayNo {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly versions = VERSIONS;

  protected readonly version = signal<Version>('check');
  protected readonly guess = signal<number | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<number | null>(null);

  protected readonly code = computed(() => CODE[this.version()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.version()]);

  private readonly run = computed(() =>
    this.predicted() === null ? null : recording.runs[this.version()],
  );

  /** The two requests side by side, one moment on each row. */
  protected readonly steps = computed(() => {
    const run = this.run();
    const both = (cell: (status: number) => string) => run?.statuses.map(cell) ?? ['?', '?'];
    return [
      // Both were waiting to save, so both had already been told that the email was free.
      { does: 'Asks: is it taken?', cells: both(() => 'no') },
      { does: 'Saves', cells: both((status) => (status === 201 ? 'saved' : 'refused')) },
      { does: 'Answers', cells: both((status) => ANSWERS[status]) },
    ];
  });

  protected readonly saved = computed(() =>
    Array.from({ length: this.run()?.rows ?? 0 }, () => recording.email),
  );

  protected readonly verdict = computed(() => {
    const run = this.run();
    if (!run) return '';
    return this.predicted() === run.rows
      ? `Right: ${accounts(run.rows)}.`
      : `You said ${this.predicted()}. The database has ${accounts(run.rows)}.`;
  });

  protected choose(version: Version): void {
    this.version.set(version);
    this.guess.set(null);
    this.predicted.set(null);
  }

  protected replay(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.predicted.set(guess);
    this.progress.complete(this.slug());
  }
}
