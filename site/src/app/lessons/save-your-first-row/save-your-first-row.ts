import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DbRow, DbTable } from '../../lesson/db-table';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'An empty list';
const GUESSES = ['The list with Dune', RIGHT, 'An error'] as const;
type Guess = (typeof GUESSES)[number];

type Database = 'memory' | 'file';

const DATABASES: readonly SettingOption<Database>[] = [
  { value: 'memory', label: 'In memory', note: 'what you get' },
  { value: 'file', label: 'In a file' },
];

/** The rows of a recorded list of books. */
const rowsOf = (json: string): readonly DbRow[] =>
  (JSON.parse(json) as { id: number; title: string }[]).map(({ id, title }) => ({
    cells: [id, title],
  }));

@Component({
  selector: 'app-save-your-first-row',
  imports: [BuildIt, CodeBehind, CodeSample, DbTable, DeepDive, Experiment, Setting],
  templateUrl: './save-your-first-row.html',
  styleUrls: ['../../lesson/lesson.css', './save-your-first-row.css'],
})
export class SaveYourFirstRow {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly databases = DATABASES;
  protected readonly recording = recording;
  protected readonly columns = ['id', 'title'];
  protected readonly saved = rowsOf(recording.runs[0].before);

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly database = signal<Database>('memory');

  /** What the second start found; null before the first run. */
  protected readonly after = computed(() =>
    this.answered()
      ? recording.runs.find(({ database }) => database === this.database())!.after
      : null,
  );
  protected readonly left = computed(() => {
    const after = this.after();
    return after === null ? null : rowsOf(after);
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.database.set('memory');
    this.progress.complete(this.slug());
  }
}
