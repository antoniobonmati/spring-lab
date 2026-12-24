import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES: readonly number[] = [200, 201, 204];
/** The status of the method that only returns the book. */
const RIGHT = recording.exchanges.find(({ version }) => version === 'plain')!.status;

type Version = 'plain' | 'status' | 'entity';

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'plain', label: 'Returns the Book' },
  { value: 'status', label: 'Has @ResponseStatus too' },
  { value: 'entity', label: 'Returns a ResponseEntity' },
];

/** The standard names of the recorded statuses. */
const REASONS: Record<number, string> = { 200: 'OK', 201: 'Created' };

@Component({
  selector: 'app-created-not-just-ok',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './created-not-just-ok.html',
  styleUrls: ['../../lesson/lesson.css', './created-not-just-ok.css'],
})
export class CreatedNotJustOk {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly versions = VERSIONS;
  protected readonly sent = recording.sent;
  protected readonly follow = recording.follow;
  protected readonly bookCode = recording.book;
  protected readonly newBookCode = recording.newBook;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<number | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<number | null>(null);
  protected readonly version = signal<Version>('plain');

  protected readonly controllerCode = computed(() => recording[this.version()]);
  protected readonly response = computed(() =>
    this.answered() === null
      ? null
      : recording.exchanges.find(({ version }) => version === this.version())!,
  );
  protected readonly reason = computed(() => REASONS[this.response()?.status ?? 0]);
  /** The line of the controller that decides the status. */
  protected readonly mark = computed(
    () =>
      ({
        plain: 'return book;',
        status: '@ResponseStatus(HttpStatus.CREATED)',
        entity: 'ResponseEntity.created(address).body(book)',
      })[this.version()],
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('plain');
    this.progress.complete(this.slug());
  }
}
