import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Change = keyof typeof recording.runs;

const CHANGES: readonly SettingOption<Change>[] = [
  { value: 'columnInV1', label: 'add a price column inside V1' },
  { value: 'commentInV1', label: 'only fix a typo in a comment of V1' },
  { value: 'newFile', label: 'add the column in a new file, V2' },
];

// The piece of the recorded file that each change is about.
const MARKS: Record<Change, string> = {
  columnInV1: 'price numeric(10, 2)',
  commentInV1: 'The products of the shop.',
  newFile: 'add column price numeric(10, 2)',
};

const OUTCOMES = ['Starts, same table', 'Starts, new column', 'Does not start'] as const;
type Outcome = (typeof OUTCOMES)[number];

const PHRASES: Record<Outcome, string> = {
  'Starts, same table': 'it starts, with the same table',
  'Starts, new column': 'it starts, with the new column',
  'Does not start': 'it does not start',
};

const EXPLANATIONS: Record<Change, string> = {
  columnInV1:
    'Flyway wrote down that version 1 ran, with a checksum of the file. Today the file does not match, so Flyway stops the application while it starts. The price column was never created. The two products are still there.',
  commentInV1:
    'The checksum covers the whole file, not just what the SQL does. One corrected word in a comment changes it, and the application stops, just as for a new column.',
  newFile:
    'Flyway found version 1 in its history and skipped it. Version 2 was new, so it ran it once and wrote it down. Every database that starts this application gets to the same table this way, yours and production.',
};

function outcomeOf(change: Change): Outcome {
  const run = recording.runs[change];
  if (!run.started) return 'Does not start';
  return run.after.columns.length > recording.before.columns.length
    ? 'Starts, new column'
    : 'Starts, same table';
}

@Component({
  selector: 'app-your-first-migration',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './your-first-migration.html',
  styleUrls: ['../../lesson/lesson.css', './your-first-migration.css'],
})
export class YourFirstMigration {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly changes = CHANGES;
  protected readonly outcomes = OUTCOMES;

  protected readonly change = signal<Change>('columnInV1');
  protected readonly guess = signal<Outcome | null>(null);
  /** What the visitor predicted for the run they are looking at. */
  protected readonly predicted = signal<Outcome | null>(null);

  private readonly run = computed(() => recording.runs[this.change()]);

  protected readonly changedFile = computed(() => this.run().files[this.run().files.length - 1]);
  protected readonly mark = computed(() => MARKS[this.change()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.change()]);

  protected readonly after = computed(() => (this.predicted() ? this.run() : null));
  protected readonly tables = computed(() => this.after()?.after ?? recording.before);

  protected readonly files = computed(() => {
    const after = this.after();
    const ranBefore = new Set(recording.before.history.map((entry) => entry.version));
    return this.run().files.map(({ file }) => {
      const version = file.slice(1, file.indexOf('__'));
      let state = '?';
      if (after && !ranBefore.has(version)) state = 'Ran now';
      else if (after) state = after.started ? 'Already ran, skipped' : 'Changed since it ran';
      return { file, state };
    });
  });

  protected readonly verdict = computed(() => {
    const predicted = this.predicted();
    if (!predicted) return '';
    const outcome = outcomeOf(this.change());
    return predicted === outcome
      ? `Right: ${PHRASES[outcome]}.`
      : `You said “${predicted}”. In fact ${PHRASES[outcome]}.`;
  });

  protected choose(change: Change): void {
    this.change.set(change);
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
