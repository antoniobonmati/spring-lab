import { Component, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['HelloController', 'Greeter', 'GuestList'] as const;
/** The class whose constructor printed first. */
const RIGHT = recording.printed[0].replace(' made', '');
type Guess = (typeof GUESSES)[number];

/** Each class with what its recorded constructor asks for, and when it was made. */
const CLASSES = [recording.controller, recording.greeter, recording.guestList].map((code) => {
  const [constructor, name] = /(\w+)\([^)]*\)(?= \{)/.exec(code)!;
  return { name, constructor, turn: recording.printed.indexOf(`${name} made`) + 1 };
});

@Component({
  selector: 'app-ask-for-it-in-the-constructor',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment],
  templateUrl: './ask-for-it-in-the-constructor.html',
  styleUrls: ['../../lesson/lesson.css', './ask-for-it-in-the-constructor.css'],
})
export class AskForItInTheConstructor {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly classes = CLASSES;
  protected readonly printed = recording.printed;
  protected readonly answer = recording.answer;
  protected readonly controllerCode = recording.controller;
  protected readonly greeterCode = recording.greeter;
  protected readonly guestListCode = recording.guestList;
  protected readonly solutionCode = recording.solution;
  protected readonly solutionControllerCode = recording.solutionController;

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
