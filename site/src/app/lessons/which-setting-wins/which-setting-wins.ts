import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Extra = keyof typeof recording.runs;
type Place = keyof typeof recording.values;

const EXTRAS: readonly SettingOption<Extra>[] = [
  { value: 'files', label: 'nothing more' },
  { value: 'variable', label: 'a GREETING environment variable' },
  { value: 'argument', label: 'that variable and a --greeting argument' },
];

// Each place that sets the greeting, weakest looking first: the order gives nothing away.
const PLACES: Record<Place, string> = {
  jar: 'plain file in the jar',
  jarProd: 'prod file in the jar',
  outside: 'plain file outside the jar',
  variable: 'GREETING variable',
  argument: '--greeting argument',
};

const EXPLANATIONS: Record<Extra, string> = {
  files:
    'The plain file outside the jar beats the prod file inside it. Spring Boot reads everything packaged first, profile or not, and everything outside after it. A profile only beats a plain file in the same place.',
  variable:
    'Environment variables are above every config file, inside or outside the jar. The name is GREETING because variables are written in capitals.',
  argument:
    'A command line argument is above the variable and every file. The others are still there; they are simply never reached.',
};

interface Result {
  readonly guess: string;
  readonly answer: string;
  readonly explanation: string;
}

interface Layer {
  readonly place: string;
  readonly value: string;
  /** The property source as the environment names it, once the run has shown it. */
  readonly source: string;
}

@Component({
  selector: 'app-which-setting-wins',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './which-setting-wins.html',
  styleUrls: ['../../lesson/lesson.css', './which-setting-wins.css'],
})
export class WhichSettingWins {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = Object.values(PLACES);
  protected readonly extras = EXTRAS;
  protected readonly springBoot = recording.springBoot;
  protected readonly jarPlain = recording.jarFiles['application.properties'].trim();
  protected readonly jarProd = recording.jarFiles['application-prod.properties'].trim();
  protected readonly outside = recording.outsideFiles['application.properties'].trim();
  protected readonly greetingLogCode = recording.greetingLog;

  protected readonly extra = signal<Extra>('files');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  private readonly recorded = computed(() => recording.runs[this.extra()]);

  protected readonly start = computed(() => {
    const variables = Object.entries(this.recorded().variables).map(
      ([name, value]) => `${name}=${value}`,
    );
    return [...variables, ...this.recorded().arguments].join('\n');
  });

  protected readonly logged = computed(() => (this.result() ? this.recorded().logged : '?'));

  // Before the run, the places as a person would list them; after it, the order Spring keeps them.
  protected readonly layers = computed<readonly Layer[]>(() => {
    const sources = this.recorded().sources;
    const layer = (value: string, source: string): Layer => {
      const place = (Object.keys(PLACES) as Place[]).find(
        (key) => recording.values[key] === value,
      )!;
      return { place: PLACES[place], value, source };
    };
    if (this.result()) return sources.map(({ value, name }) => layer(value, name));
    const given: string[] = Object.values(recording.values);
    return given
      .filter((value) => sources.some((source) => source.value === value))
      .map((value) => layer(value, ''));
  });

  protected choose(extra: Extra): void {
    this.extra.set(extra);
    this.guess.set(null);
    this.result.set(null);
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    // The environment keeps its sources strongest first.
    const winner = this.recorded().sources[0].value;
    const answer = (Object.keys(PLACES) as Place[]).find(
      (key) => recording.values[key] === winner,
    )!;
    this.result.set({ guess, answer: PLACES[answer], explanation: EXPLANATIONS[this.extra()] });
    this.progress.complete(this.slug());
  }
}
