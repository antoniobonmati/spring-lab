import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Arrives = 'listed' | 'imported';
type Yours = 'own' | 'none';
type Start = keyof typeof recording.runs;

const ARRIVES: readonly SettingOption<Arrives>[] = [
  { value: 'listed', label: 'its AutoConfiguration.imports file' },
  { value: 'imported', label: '@Import on your application class' },
];

const YOURS: readonly SettingOption<Yours>[] = [
  { value: 'own', label: 'a Greeter that says Bonjour' },
  { value: 'none', label: 'no Greeter' },
];

const FAILS = 'it does not start';

const EXPLANATIONS: Record<Start, string> = {
  'listed-own':
    'Spring Boot reads listed classes after all of yours. When the starter looked for a Greeter, yours was already registered, so it stepped back.',
  'listed-none':
    'The starter looked for a Greeter, found none and added its own. That is all a default is.',
  'imported-own':
    'An imported class is registered before the class that imports it. The starter looked before your Greeter was there, added its own, and then yours arrived too. The controller cannot choose between two.',
  'imported-none':
    'With no Greeter of yours, importing gives the same result as listing. That is why this mistake can live for a long time.',
};

// The class that was run, and the piece of it that decides.
const MARKS: Record<Start, string> = {
  'listed-own': 'Greeter frenchGreeter()',
  'listed-none': '',
  'imported-own': '@Import(GreetingAutoConfiguration.class)',
  'imported-none': '@Import(GreetingAutoConfiguration.class)',
};

interface Step {
  readonly text: string;
  readonly by: 'starter' | 'yours';
}

/** What Spring did, in the order the recording shows the Greeter beans were registered. */
function steps(greeters: readonly string[], starterMatched: boolean): readonly Step[] {
  const yours: readonly Step[] = greeters.includes('frenchGreeter')
    ? [{ text: 'frenchGreeter, yours, is registered', by: 'yours' }]
    : [];
  return starterMatched
    ? [
        { text: 'The starter looks for a Greeter and finds none', by: 'starter' },
        { text: 'starterGreeter is registered', by: 'starter' },
        ...yours,
      ]
    : [
        ...yours,
        { text: 'The starter looks for a Greeter and finds yours', by: 'starter' },
        { text: 'starterGreeter is not registered', by: 'starter' },
      ];
}

interface Result {
  readonly guess: string;
  readonly answer: string;
  readonly explanation: string;
}

@Component({
  selector: 'app-write-your-own-starter',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './write-your-own-starter.html',
  styleUrls: ['../../lesson/lesson.css', './write-your-own-starter.css'],
})
export class WriteYourOwnStarter {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly choices = ['Hello', 'Bonjour', FAILS];
  protected readonly arrivals = ARRIVES;
  protected readonly yourGreeters = YOURS;
  protected readonly springBoot = recording.springBoot;
  protected readonly greeterCode = recording.greeter;
  protected readonly starterCode = recording.autoConfiguration;
  protected readonly imports = recording.imports;
  protected readonly controllerCode = recording.controller;
  protected readonly ownCode = recording.apps['listed-own'];

  protected readonly arrives = signal<Arrives>('imported');
  protected readonly yours = signal<Yours>('own');
  protected readonly guess = signal<string | null>(null);
  protected readonly result = signal<Result | null>(null);

  private readonly start = computed((): Start => `${this.arrives()}-${this.yours()}`);
  protected readonly appCode = computed(() => recording.apps[this.start()]);
  protected readonly mark = computed(() => MARKS[this.start()]);
  // What the run showed, or nothing before it.
  protected readonly seen = computed(() => this.result() && recording.runs[this.start()]);
  protected readonly steps = computed(() => {
    const seen = this.seen();
    return seen ? steps(seen.greeters, seen.starterMatched) : [];
  });

  protected arriveThrough(arrives: Arrives): void {
    this.arrives.set(arrives);
    this.reset();
  }

  protected declare(yours: Yours): void {
    this.yours.set(yours);
    this.reset();
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    const answer = recording.runs[this.start()].answer ?? FAILS;
    this.result.set({ guess, answer, explanation: EXPLANATIONS[this.start()] });
    this.progress.complete(this.slug());
  }

  private reset(): void {
    this.guess.set(null);
    this.result.set(null);
  }
}
