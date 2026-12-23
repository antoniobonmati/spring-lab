import { Component, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'None';
const GUESSES = [RIGHT, 'One', 'Both'] as const;
type Guess = (typeof GUESSES)[number];

/** The files of one recorded program, and whether the new need changed each. */
function program(title: string, { before, after }: typeof recording.made) {
  return {
    title,
    files: [
      { name: 'Greeter.java', controller: false, edited: before.greeter !== after.greeter },
      {
        name: 'HelloController.java',
        controller: true,
        edited: before.helloController !== after.helloController,
      },
      {
        name: 'ByeController.java',
        controller: true,
        edited: before.byeController !== after.byeController,
      },
    ],
  };
}

@Component({
  selector: 'app-why-not-just-use-new',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment],
  templateUrl: './why-not-just-use-new.html',
  styleUrls: ['../../lesson/lesson.css', './why-not-just-use-new.css'],
})
export class WhyNotJustUseNew {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly programs = [
    program('Controllers that ask', recording.asked),
    program('Controllers that use new', recording.made),
  ];
  protected readonly answers = recording.asked.answers;
  protected readonly made = recording.made;
  protected readonly asked = recording.asked;
  protected readonly solutionCode = recording.solution;
  protected readonly solutionMarkCode = recording.solutionMark;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.progress.complete(this.slug());
  }
}
