import { Component, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'More than 30';
const GUESSES = ['Just 1', 'About 10', RIGHT] as const;
type Guess = (typeof GUESSES)[number];

/** What each shelf of the recording is for. */
const SHELF_NOTES: Record<string, { readonly title: string; readonly why: string }> = {
  server: {
    title: 'The web server',
    why: 'Tomcat waits for requests. It is why you installed none.',
  },
  web: { title: 'The web', why: 'Gets each request to your method and writes the response.' },
  json: { title: 'JSON', why: 'Jackson turns Java objects into JSON text, and back.' },
  logging: { title: 'Logging', why: 'Writes the lines you see while the program runs.' },
  spring: { title: 'Spring itself', why: 'Creates and connects the parts of your program.' },
  helpers: { title: 'Helpers', why: 'Small libraries that the others use.' },
  starters: { title: 'Starters', why: 'Lists with no code: they only name other libraries.' },
};

@Component({
  selector: 'app-what-did-the-starter-bring',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment],
  templateUrl: './what-did-the-starter-bring.html',
  styleUrls: ['../../lesson/lesson.css', './what-did-the-starter-bring.css'],
})
export class WhatDidTheStarterBring {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly total = recording.total;
  protected readonly asks = recording.asks;
  protected readonly starters = recording.shelves.find((shelf) => shelf.id === 'starters')
    ?.libraries.length;
  protected readonly shelves = recording.shelves.map((shelf) => ({
    ...shelf,
    ...SHELF_NOTES[shelf.id],
  }));
  protected readonly parentCode = recording.parent;
  protected readonly versionLine = `<version>${recording.springBoot}</version>`;
  protected readonly dependencyCode = recording.dependency;
  protected readonly solutionCode = recording.solution;
  protected readonly book = recording.book;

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
