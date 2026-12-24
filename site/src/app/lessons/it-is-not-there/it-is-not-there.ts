import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['200, with nothing', '404: not found', '500: server error'] as const;
type Guess = (typeof GUESSES)[number];

type Version = 'null' | 'optional' | 'thrown';

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'null', label: 'Returns what the map gives' },
  { value: 'optional', label: 'Returns ResponseEntity.of' },
  { value: 'thrown', label: 'Throws ResponseStatusException' },
];

/** The recorded code of each version, and the line in it that decides. */
const CODE: Record<Version, { code: string; mark: string }> = {
  null: { code: recording.nothing, mark: 'return books.get(id);' },
  optional: {
    code: recording.optional,
    mark: 'ResponseEntity.of(Optional.ofNullable(books.get(id)))',
  },
  thrown: { code: recording.thrown, mark: 'throw new ResponseStatusException' },
};

/** What the method does with a book that is there, and with one that is not. */
const DOES: Record<Version, { found: string; missing: string }> = {
  null: { found: 'returns a Book', missing: 'returns null' },
  optional: { found: 'returns 200 with a Book', missing: 'returns 404' },
  thrown: { found: 'returns a Book', missing: 'throws ResponseStatusException' },
};

const MISSING = '/books/99';

const PATHS = [
  { value: '/books/1', label: '/books/1' },
  { value: MISSING, label: MISSING },
];

/** The status of the missing book in the first version, and the guess it makes right. */
const STATUS = recording.exchanges.find(
  ({ version, path }) => version === 'null' && path === MISSING,
)!.status;
const RIGHT = GUESSES.find((guess) => guess.startsWith(`${STATUS}`));

@Component({
  selector: 'app-it-is-not-there',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './it-is-not-there.html',
  styleUrls: ['../../lesson/lesson.css', './it-is-not-there.css'],
})
export class ItIsNotThere {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly status = STATUS;
  protected readonly springBoot = recording.springBoot;
  protected readonly versions = VERSIONS;
  protected readonly paths = PATHS;
  protected readonly settingCode = recording.setting;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly version = signal<Version>('null');
  protected readonly path = signal(MISSING);

  protected readonly controller = computed(() => CODE[this.version()]);
  protected readonly response = computed(() =>
    this.answered()
      ? recording.exchanges.find(
          ({ version, path }) => version === this.version() && path === this.path(),
        )!
      : null,
  );
  protected readonly does = computed(() => {
    if (!this.answered()) return '?';
    return DOES[this.version()][this.path() === MISSING ? 'missing' : 'found'];
  });
  /** The books of the recorded controllers, and the number nobody has. */
  protected readonly shelf = computed(() =>
    [
      { id: 1, title: 'Emma' },
      { id: 2, title: 'Dune' },
      { id: 99, title: null },
    ].map((book) => ({ ...book, asked: this.path() === `/books/${book.id}` })),
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('null');
    this.path.set(MISSING);
    this.progress.complete(this.slug());
  }
}
