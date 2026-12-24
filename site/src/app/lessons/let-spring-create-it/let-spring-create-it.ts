import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['1', '2', 'One for each request'] as const;
/** How many times the program said it made one. */
const RIGHT = String(
  recording.after.printed.filter((line) => line === 'A Greeter was made').length,
);
type Guess = (typeof GUESSES)[number];

@Component({
  selector: 'app-let-spring-create-it',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment],
  templateUrl: './let-spring-create-it.html',
  styleUrls: ['../../lesson/lesson.css', './let-spring-create-it.css'],
})
export class LetSpringCreateIt {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly greeterCode = recording.after.greeter;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);

  /** What the program did: without the annotation until the run, with it after. */
  protected readonly shown = computed(() => (this.answered() ? recording.after : recording.before));

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.progress.complete(this.slug());
  }
}
