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

const RIGHT = 'Two books';
const GUESSES = ['One book, renamed', RIGHT, 'One book, still Emma'] as const;
type Guess = (typeof GUESSES)[number];

type Saves = 'new' | 'found';

const SAVES: readonly SettingOption<Saves>[] = [
  { value: 'new', label: 'A new Book' },
  { value: 'found', label: 'The book it found' },
];

const NOTHING = 'nothing';

const THEN = [
  { value: NOTHING, label: 'Nothing more' },
  { value: 'DELETE /books/99', label: 'DELETE /books/99' },
  { value: 'DELETE /books/1', label: 'DELETE /books/1' },
];

@Component({
  selector: 'app-change-it-delete-it',
  imports: [BuildIt, CodeBehind, CodeSample, DbTable, DeepDive, Experiment, Setting],
  templateUrl: './change-it-delete-it.html',
  styleUrls: ['../../lesson/lesson.css', './change-it-delete-it.css'],
})
export class ChangeItDeleteIt {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly saving = SAVES;
  protected readonly following = THEN;
  protected readonly recording = recording;
  protected readonly columns = ['id', 'title'];
  protected readonly before: readonly DbRow[] = recording.before.map(({ id, title }) => ({
    cells: [id, title],
  }));

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly saves = signal<Saves>('new');
  protected readonly followUp = signal(NOTHING);

  private readonly steps = computed(
    () => recording.runs.find(({ saves }) => saves === this.saves())!.steps,
  );
  /** The request that changes the book, and the one chosen after it. */
  private readonly sent = computed(() => {
    const [put, ...others] = this.steps();
    const next = others.find(({ request }) => request === this.followUp());
    return next ? [put, next] : [put];
  });
  protected readonly requests = computed(() =>
    this.answered()
      ? this.sent().map(({ request, status }) => ({ request, status: String(status) }))
      : [{ request: 'PUT /books/1', status: '?' }],
  );
  protected readonly after = computed<readonly DbRow[] | null>(() => {
    if (!this.answered()) return null;
    const last = this.sent().at(-1)!;
    return last.rows.map(({ id, title }) => {
      const was = recording.before.find((row) => row.id === id);
      // Only the answer to the change itself says what that change did.
      const note =
        this.sent().length > 1 ? '' : !was ? 'new' : was.title !== title ? 'changed' : '';
      return { cells: [id, title], note: note || undefined };
    });
  });
  protected readonly controller = computed(() => recording[this.saves()]);

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.saves.set('new');
    this.followUp.set(NOTHING);
    this.progress.complete(this.slug());
  }
}
