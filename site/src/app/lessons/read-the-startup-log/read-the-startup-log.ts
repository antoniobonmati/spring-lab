import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Progress } from '../../progress';
import recording from './recording.json';

const RIGHT = 'It stops with an error';
const GUESSES = ['It starts on port 8081', 'Both use port 8080', RIGHT] as const;
type Guess = (typeof GUESSES)[number];

/** What a line of the log means, found by a piece of its message. */
const MEANINGS: readonly (readonly [piece: string, meaning: string])[] = [
  [
    'Starting HelloApplication',
    'The program begins: which class started it, and which Java runs it.',
  ],
  [
    'No active profile',
    'A profile is a named group of settings. You chose none, so the usual ones apply. This level comes back to it.',
  ],
  [
    'Tomcat initialized',
    'The web server is being prepared. It is not listening yet: this line does not mean the port is yours.',
  ],
  ['Starting service', 'Tomcat, the web server inside your program, reports on its own start.'],
  [
    'Starting Servlet engine',
    'Tomcat’s version. A servlet is Java’s standard way to handle web requests.',
  ],
  [
    'Root WebApplicationContext',
    'Spring has set up the objects your web application needs, and reports how long it took.',
  ],
  [
    'Tomcat started',
    'Now the server listens, on this port. “Context path /” means your addresses begin right after it.',
  ],
  ['Started HelloApplication', 'Start-up is over. Your program is ready for requests.'],
  [
    'Exception encountered',
    'Something went wrong while starting, so Spring gives up. The words you need come further down.',
  ],
  [
    'Error starting ApplicationContext',
    'A hint for harder problems: you can ask for much more detail. Not needed here.',
  ],
  [
    'APPLICATION FAILED TO START',
    'Spring Boot’s own report, written for you. Description says what happened. Action says what to try.',
  ],
];

@Component({
  selector: 'app-read-the-startup-log',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment],
  templateUrl: './read-the-startup-log.html',
  styleUrls: ['../../lesson/lesson.css', './read-the-startup-log.css'],
})
export class ReadTheStartupLog {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly banner = recording.banner.join('\n');
  protected readonly wholeLine = recording.wholeLine;
  protected readonly applicationCode = recording.application;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  /** The line whose meaning is shown, as “copy-line”. */
  protected readonly open = signal('');

  protected readonly copies = computed(() => {
    const first = { title: 'First copy, still running', lines: recording.first };
    const all = this.answered()
      ? [first, { title: 'Second copy', lines: recording.second }]
      : [first];
    return all.map((copy) => ({
      ...copy,
      lines: copy.lines.map((line) => ({
        ...line,
        meaning: MEANINGS.find(([piece]) => line.message.includes(piece))?.[1],
      })),
    }));
  });

  protected toggle(line: string): void {
    this.open.update((open) => (open === line ? '' : line));
  }

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.progress.complete(this.slug());
  }
}
