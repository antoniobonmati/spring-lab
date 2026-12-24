import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['All three books', 'An empty list', '400: bad request'] as const;
/** The status of /books with nothing after it, and the guess it makes right. */
const STATUS = recording.required.find(({ path }) => path === '/books')!.status;
const RIGHT = GUESSES.find((guess) => guess.startsWith(`${STATUS}:`));
type Guess = (typeof GUESSES)[number];

const VERSIONS = [
  { value: 'required', label: '@RequestParam String author' },
  { value: 'optional', label: '@RequestParam(required = false) String author' },
] as const;
type Version = (typeof VERSIONS)[number]['value'];

@Component({
  selector: 'app-filter-with-the-query',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './filter-with-the-query.html',
  styleUrls: ['../../lesson/lesson.css', './filter-with-the-query.css'],
})
export class FilterWithTheQuery {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly status = STATUS;
  protected readonly versions = VERSIONS;
  protected readonly addresses = recording.required.map(({ path }) => ({
    value: path,
    label: path,
  }));
  protected readonly springBoot = recording.springBoot;
  protected readonly requiredCode = recording.requiredController;
  protected readonly optionalCode = recording.optionalController;
  protected readonly bookCode = recording.book;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly version = signal<Version>('required');
  protected readonly address = signal('/books');

  /** The recorded response to the chosen address; nothing before the run. */
  protected readonly response = computed(() =>
    this.answered()
      ? recording[this.version()].find((exchange) => exchange.path === this.address())!
      : null,
  );
  protected readonly shelf = computed(() => {
    const titles = this.response()?.titles;
    return recording.books.map((book) => ({
      ...book,
      returned: titles ? titles.includes(book.title) : false,
    }));
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('required');
    this.address.set('/books');
    this.progress.complete(this.slug());
  }
}
