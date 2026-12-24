import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['200: Hello!', '404: nothing there', '405: not that way'] as const;
type Guess = (typeof GUESSES)[number];

const keyOf = ({ method, path }: (typeof recording.exchanges)[number]) => `${method} ${path}`;

/** The standard names of the recorded statuses. */
const REASONS: Record<number, string> = {
  200: 'OK',
  404: 'Not Found',
  405: 'Method Not Allowed',
};

/** The request the question is about. */
const ASKED = recording.exchanges.find(({ method }) => method === 'POST')!;
/** The guess that the recorded status makes right. */
const RIGHT = GUESSES.find((guess) => guess.startsWith(`${ASKED.status}:`));

@Component({
  selector: 'app-answer-a-get',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './answer-a-get.html',
  styleUrls: ['../../lesson/lesson.css', './answer-a-get.css'],
})
export class AnswerAGet {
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

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.picked.set(keyOf(ASKED));
    this.progress.complete(this.slug());
  }
}
