import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DbTable } from '../../lesson/db-table';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['200, with Dune', '404: not found', '500: server error'] as const;
/** The status of finding the book that has one constructor, and the guess it makes right. */
const STATUS = recording.runs
  .find(({ book }) => book === 'one')!
  .answers.find(({ request }) => request === 'GET /books/1')!.status;
const RIGHT = GUESSES.find((guess) => guess.startsWith(`${STATUS}:`));
type Guess = (typeof GUESSES)[number];

type Constructors = 'one' | 'both';

const CONSTRUCTORS: readonly SettingOption<Constructors>[] = [
  { value: 'one', label: 'Only Book(String title)' },
  { value: 'both', label: 'Also an empty Book()' },
];

const MISSING = '/books/99';

const PATHS = [
  { value: '/books/1', label: '/books/1' },
  { value: MISSING, label: MISSING },
];

const STEPS = ['Make an empty Book', 'Fill in id and title'];

@Component({
  selector: 'app-find-it-again',
  imports: [BuildIt, CodeBehind, CodeSample, DbTable, DeepDive, Experiment, Setting],
  templateUrl: './find-it-again.html',
  styleUrls: ['../../lesson/lesson.css', './find-it-again.css'],
})
export class FindItAgain {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly status = STATUS;
  protected readonly constructors = CONSTRUCTORS;
  protected readonly paths = PATHS;
  protected readonly recording = recording;
  protected readonly columns = ['id', 'title'];
  protected readonly rows = [{ cells: [1, 'Dune'] }];

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly book = signal<Constructors>('one');
  protected readonly path = signal('/books/1');

  private readonly shown = computed(() => recording.runs.find(({ book }) => book === this.book())!);
  protected readonly response = computed(() =>
    this.answered()
      ? this.shown().answers.find(({ request }) => request === `GET ${this.path()}`)!
      : null,
  );
  protected readonly bookCode = computed(() => recording[this.book()]);
  /** How far JPA got with building a Book from a row. */
  protected readonly steps = computed(() => {
    const response = this.response();
    const results = !response
      ? ['?', '?']
      : response.status === 500
        ? [`failed: ${this.shown().problem}`, 'never happens']
        : response.status === 404
          ? ['not needed', 'not needed']
          : ['done', 'done'];
    return STEPS.map((name, index) => ({
      name,
      result: results[index],
      failed: results[index].startsWith('failed'),
    }));
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.book.set('one');
    this.path.set('/books/1');
    this.progress.complete(this.slug());
  }
}
