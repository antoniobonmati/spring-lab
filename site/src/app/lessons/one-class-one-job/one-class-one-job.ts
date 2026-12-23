import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'Nothing from Spring';
const GUESSES = ['An annotation', 'A line in HelloApplication', RIGHT] as const;
type Guess = (typeof GUESSES)[number];

const WEB = 'The web: answers /hello';
const WORDS = 'The words: builds the greeting';

/** The annotations in a recorded class, as its card lists them. */
const annotationsOf = (code: string) => code.match(/@\w+(\(.*\))?/g) ?? [];

@Component({
  selector: 'app-one-class-one-job',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment],
  templateUrl: './one-class-one-job.html',
  styleUrls: ['../../lesson/lesson.css', './one-class-one-job.css'],
})
export class OneClassOneJob {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly before = recording.together;
  protected readonly after = recording.split;
  protected readonly greeterCode = recording.greeter;
  protected readonly guestListCode = recording.guestList;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);

  /** The classes of the program, as they are before and after the split. */
  protected readonly classes = computed(() =>
    this.answered()
      ? [
          {
            name: 'HelloController',
            annotations: annotationsOf(recording.split.controller),
            jobs: [WEB],
          },
          { name: 'Greeter', annotations: annotationsOf(recording.greeter), jobs: [WORDS] },
        ]
      : [
          {
            name: 'HelloController',
            annotations: annotationsOf(recording.together.controller),
            jobs: [WEB, WORDS],
          },
        ],
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.progress.complete(this.slug());
  }
}
