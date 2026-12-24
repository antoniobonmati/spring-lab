import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES: readonly number[] = [3, 1, 0];
/** How many rules the empty body broke, with no @NotBlank or @NotNull. */
const RIGHT = recording.exchanges.find(({ required, name }) => !required && name === 'nothing')!
  .broken.length;

type Version = 'optional' | 'required';

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'optional', label: 'A rule on each part' },
  { value: 'required', label: 'With @NotBlank and @NotNull too' },
];

/** What is different about each recorded body. */
const LABELS: Record<string, string> = {
  nothing: 'Nothing at all',
  blanks: 'Spaces and an empty text',
  wrong: 'Three wrong values',
  good: 'Three good values',
};

const BODIES = recording.exchanges
  .filter(({ required }) => !required)
  .map(({ name }) => ({ value: name, label: LABELS[name] }));

/** The parts of the record, each with the rules its own source puts on it. */
function parts(record: string) {
  return [...record.matchAll(/^\s*(@.+) (?:String|Integer) (\w+)/gm)].map(([, rules, name]) => ({
    name,
    rules,
  }));
}

@Component({
  selector: 'app-rules-that-fit-the-field',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './rules-that-fit-the-field.html',
  styleUrls: ['../../lesson/lesson.css', './rules-that-fit-the-field.css'],
})
export class RulesThatFitTheField {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly versions = VERSIONS;
  protected readonly bodies = BODIES;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionBookCode = recording.solutionBook;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<number | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<number | null>(null);
  protected readonly version = signal<Version>('optional');
  protected readonly picked = signal(recording.exchanges[0].name);

  protected readonly recordCode = computed(() => recording[this.version()]);
  protected readonly sent = computed(() => {
    const required = this.version() === 'required';
    return recording.exchanges.find(
      (exchange) => exchange.required === required && exchange.name === this.picked(),
    )!;
  });
  protected readonly response = computed(() => (this.answered() === null ? null : this.sent()));
  protected readonly fields = computed(() => {
    const body = JSON.parse(this.sent().body) as Record<string, unknown>;
    const response = this.response();
    return parts(this.recordCode()).map(({ name, rules }) => {
      const broken = response?.broken.find(({ field }) => field === name);
      return {
        name,
        rules,
        value: name in body ? JSON.stringify(body[name]) : 'nothing',
        verdict: response ? (broken?.message ?? 'passes') : '?',
        state: response ? (broken ? 'broken' : 'passes') : null,
      };
    });
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('optional');
    this.picked.set(recording.exchanges[0].name);
    this.progress.complete(this.slug());
  }
}
