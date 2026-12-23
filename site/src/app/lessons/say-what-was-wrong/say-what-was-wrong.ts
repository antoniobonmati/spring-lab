import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'Neither';
const GUESSES = ['Both', 'Only the first', RIGHT] as const;
type Guess = (typeof GUESSES)[number];

/** What each recorded version of the program does, by its name in the recording. */
const PROGRAMS: Record<string, string> = {
  plain: 'Nothing more',
  problems: 'Problem details turned on',
  handler: 'A handler of its own',
};

const OPTIONS: readonly SettingOption<string>[] = recording.exchanges.map(({ version }) => ({
  value: version,
  label: PROGRAMS[version],
}));

/** The two rules the request breaks, in words. */
const BROKEN = [
  { field: 'name', what: 'is empty' },
  { field: 'age', what: '12 is under 16' },
];

@Component({
  selector: 'app-say-what-was-wrong',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './say-what-was-wrong.html',
  styleUrls: ['../../lesson/lesson.css', './say-what-was-wrong.css'],
})
export class SayWhatWasWrong {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly options = OPTIONS;
  protected readonly sent = recording.sent;
  protected readonly memberCode = recording.member;
  protected readonly handledCode = recording.handled;
  protected readonly settingCode = recording.setting;
  protected readonly solutionBookCode = recording.solutionBook;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly program = signal(recording.exchanges[0].version);

  protected readonly response = computed(() => {
    if (!this.answered()) return null;
    const exchange = recording.exchanges.find(({ version }) => version === this.program())!;
    const body = JSON.parse(exchange.body) as { errors?: Record<string, string> };
    return { ...exchange, pretty: JSON.stringify(body, null, 2), errors: body.errors ?? {} };
  });
  /** Whether the response the client holds names each broken field. */
  protected readonly broken = computed(() => {
    const response = this.response();
    return BROKEN.map((rule) => ({
      ...rule,
      named: response ? (rule.field in response.errors ? 'named' : 'not named') : '?',
    }));
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.program.set(recording.exchanges[0].version);
    this.progress.complete(this.slug());
  }
}
