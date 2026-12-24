import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['Book number 0', '404: nothing there', '400: bad request'] as const;
type Guess = (typeof GUESSES)[number];

const keyOf = ({ path }: (typeof recording.exchanges)[number]) => path;

/** The standard names of the recorded statuses. */
const REASONS: Record<number, string> = { 200: 'OK', 400: 'Bad Request', 404: 'Not Found' };

/** The path the question is about. */
const ASKED = recording.exchanges[0];
/** The guess that the recorded status makes right. */
const RIGHT = GUESSES.find((guess) => guess.startsWith(`${ASKED.status}:`));

@Component({
  selector: 'app-a-value-from-the-path',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './a-value-from-the-path.html',
  styleUrls: ['../../lesson/lesson.css', './a-value-from-the-path.css'],
})
export class AValueFromThePath {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly status = ASKED.status;
  protected readonly springBoot = recording.springBoot;
  protected readonly options = recording.exchanges.map((exchange) => ({
    value: keyOf(exchange),
    label: keyOf(exchange),
  }));
  protected readonly controllerCode = recording.controller;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  /** The request shown, as its line in the list. */
  protected readonly picked = signal(keyOf(ASKED));
  protected readonly sent = computed(() =>
    recording.exchanges.find((exchange) => keyOf(exchange) === this.picked())!,
  );

  protected readonly response = computed(() => (this.answered() ? this.sent() : null));
  protected readonly reason = computed(() => REASONS[this.sent().status]);
  /** What `{id}` did with the path: nothing to say before the run. */
  protected readonly slot = computed(() => {
    const response = this.response();
    if (!response) return '?';
    const text = /^\/books\/([^/]+)$/.exec(response.path)?.[1];
    if (text === undefined) return 'no match';
    return response.status === 200 ? `id = ${text}` : `“${text}” is no int`;
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.picked.set(keyOf(ASKED));
    this.progress.complete(this.slug());
  }
}
