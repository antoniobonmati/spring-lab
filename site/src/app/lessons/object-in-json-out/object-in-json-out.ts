import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['2', '3', '4'] as const;
/** The fields of the JSON that the first version received. */
const RIGHT = String(Object.keys(JSON.parse(recording.isLong.received)).length);
type Guess = (typeof GUESSES)[number];

const METHODS = [
  { value: 'isLong', label: 'isLong()' },
  { value: 'longRead', label: 'longRead()' },
] as const;
type Method = (typeof METHODS)[number]['value'];

@Component({
  selector: 'app-object-in-json-out',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './object-in-json-out.html',
  styleUrls: ['../../lesson/lesson.css', './object-in-json-out.css'],
})
export class ObjectInJsonOut {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly methods = METHODS;
  protected readonly springBoot = recording.springBoot;
  protected readonly sent = recording.isLong.sent;
  protected readonly withAnId = recording.withAnId;
  protected readonly newBookCode = recording.newBook;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionBookCode = recording.solutionBook;
  protected readonly solutionCode = recording.solution;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly method = signal<Method>('isLong');

  protected readonly bookCode = computed(() =>
    this.method() === 'isLong' ? recording.book : recording.renamedBook,
  );
  /** The recorded response; nothing before the run. */
  protected readonly received = computed(() =>
    this.answered() ? recording[this.method()].received : null,
  );
  /** Each field of the response, and whether the record's header names it. */
  protected readonly fields = computed(() => {
    const received = this.received();
    const header = /\(([^)]*)\)/.exec(this.bookCode())![1];
    const parts = header.split(',').map((part) => part.trim().split(' ')[1]);
    return Object.entries(JSON.parse(received ?? '{}')).map(([name, value]) => ({
      line: `"${name}": ${JSON.stringify(value)}`,
      part: parts.includes(name),
    }));
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.method.set('isLong');
    this.progress.complete(this.slug());
  }
}
