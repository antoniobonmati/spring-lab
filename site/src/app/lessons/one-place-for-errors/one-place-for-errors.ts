import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES: readonly number[] = [404, 405, 500];

type Version = 'none' | 'own' | 'all' | 'base';

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'none', label: 'No error class' },
  { value: 'own', label: 'Handles your exception' },
  { value: 'all', label: 'Handles Exception too' },
  { value: 'base', label: 'And extends ResponseEntityExceptionHandler' },
];

const YOURS = 'notFound(NotFoundException)';
const ANYTHING = 'anything(Exception)';
const INHERITED = 'ResponseEntityExceptionHandler';
const NOBODY = 'Spring’s usual handling';

/** Who can take an exception with each error class, its own methods first. */
const HANDLERS: Record<Version, readonly string[]> = {
  none: [NOBODY],
  own: [YOURS, NOBODY],
  all: [YOURS, ANYTHING, NOBODY],
  base: [YOURS, ANYTHING, INHERITED, NOBODY],
};

/** The request the question is about. */
const ASKED = 'DELETE /books/1';
/** Its status with an error class that handles Exception too. */
const RIGHT = recording.exchanges.find(
  ({ version, method, path }) => version === 'all' && `${method} ${path}` === ASKED,
)!.status;

const REQUESTS = recording.exchanges
  .filter(({ version }) => version === 'none')
  .map(({ method, path }) => ({ value: `${method} ${path}`, label: `${method} ${path}` }));

@Component({
  selector: 'app-one-place-for-errors',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './one-place-for-errors.html',
  styleUrls: ['../../lesson/lesson.css', './one-place-for-errors.css'],
})
export class OnePlaceForErrors {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly versions = VERSIONS;
  protected readonly requests = REQUESTS;
  protected readonly booksCode = recording.books;
  protected readonly authorsCode = recording.authors;
  protected readonly exceptionCode = recording.exception;
  protected readonly solutionExceptionCode = recording.solutionException;
  protected readonly solutionControllerCode = recording.solutionController;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<number | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<number | null>(null);
  protected readonly version = signal<Version>('all');
  protected readonly request = signal(ASKED);

  protected readonly errorClass = computed(() => {
    const version = this.version();
    return version === 'none' ? null : recording[version];
  });
  protected readonly response = computed(() =>
    this.answered() === null
      ? null
      : recording.exchanges.find(
          ({ version, method, path }) =>
            version === this.version() && `${method} ${path}` === this.request(),
        )!,
  );
  /** Which of the handlers took the exception, as the response shows. */
  private readonly catcher = computed(() => {
    const response = this.response();
    if (!response) return null;
    if (response.detail === 'Something went wrong.') return ANYTHING;
    if (response.thrown === 'NotFoundException') return response.detail ? YOURS : NOBODY;
    return response.version === 'base' ? INHERITED : NOBODY;
  });
  protected readonly handlers = computed(() =>
    HANDLERS[this.version()].map((name) => ({ name, catches: name === this.catcher() })),
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('all');
    this.request.set(ASKED);
    this.progress.complete(this.slug());
  }
}
