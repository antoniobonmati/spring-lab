import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['A welcome page', 'An error page', 'Nothing: it has already ended'] as const;
type Guess = (typeof GUESSES)[number];

const PLACES = {
  'pom.xml':
    'Not there. pom.xml lists what your project is made of, such as its libraries: code other people wrote.',
  'application.properties': 'Not there. application.properties holds settings, not code.',
  'A new Java class':
    'Yes. Answering is something your program does, so you write it in Java: a new class beside HelloApplication.',
} as const;
type Place = keyof typeof PLACES;

@Component({
  selector: 'app-create-and-run-your-first-application',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment],
  templateUrl: './create-and-run-your-first-application.html',
  styleUrls: ['../../lesson/lesson.css', './create-and-run-your-first-application.css'],
})
export class CreateAndRunYourFirstApplication {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly places = Object.keys(PLACES) as Place[];
  protected readonly springBoot = recording.springBoot;
  protected readonly applicationCode = recording.application;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly place = signal<Place | null>(null);

  protected readonly explanation = computed(() => {
    const place = this.place();
    return place && PLACES[place];
  });
  /** What the browser shows: nothing yet, the new project, or the project with its controller. */
  protected readonly page = computed(() => {
    if (this.place()) return recording.withController;
    return this.answered() ? recording.newProject : null;
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.progress.complete(this.slug());
  }
}
