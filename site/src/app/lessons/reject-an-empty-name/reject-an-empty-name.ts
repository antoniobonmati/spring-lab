import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['400: bad request', '500: server error', '“Welcome, !”'] as const;
/** What came back for the empty name with @NotBlank alone. */
const RIGHT = `“${recording.exchanges.find(({ valid, name }) => !valid && name === 'empty')!.answer}”`;
type Guess = (typeof GUESSES)[number];

type Version = 'unchecked' | 'checked';

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'unchecked', label: '@RequestBody Guest guest' },
  { value: 'checked', label: '@Valid @RequestBody Guest guest' },
];

/** What is different about each recorded name. */
const LABELS: Record<string, string> = {
  empty: 'An empty text',
  spaces: 'Three spaces',
  missing: 'No name at all',
  ada: 'Ada',
};

const NAMES = recording.exchanges
  .filter(({ valid }) => !valid)
  .map(({ name }) => ({ value: name, label: LABELS[name] }));

@Component({
  selector: 'app-reject-an-empty-name',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './reject-an-empty-name.html',
  styleUrls: ['../../lesson/lesson.css', './reject-an-empty-name.css'],
})
export class RejectAnEmptyName {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly versions = VERSIONS;
  protected readonly names = NAMES;
  protected readonly starterCode = recording.starter;
  protected readonly guestCode = recording.guest;
  protected readonly solutionBookCode = recording.solutionBook;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly version = signal<Version>('unchecked');
  protected readonly picked = signal(recording.exchanges[0].name);

  protected readonly controllerCode = computed(() => recording[this.version()]);
  protected readonly sent = computed(() => {
    const valid = this.version() === 'checked';
    return recording.exchanges.find(
      (exchange) => exchange.valid === valid && exchange.name === this.picked(),
    )!;
  });
  protected readonly response = computed(() => (this.answered() ? this.sent() : null));
  /** What became of the rule on the way to the method. */
  protected readonly check = computed(() => {
    const response = this.response();
    if (!response) return '?';
    if (!response.valid) return 'not checked';
    return response.status === 200 ? 'kept' : 'broken';
  });
  protected readonly method = computed(() => {
    const response = this.response();
    if (!response) return '?';
    return response.status === 200 ? 'called' : 'not called';
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('unchecked');
    this.picked.set(recording.exchanges[0].name);
    this.progress.complete(this.slug());
  }
}
