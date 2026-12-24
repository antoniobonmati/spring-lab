import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

const GUESSES = ['400: bad request', 'Got Emma, 474 pages', 'Got null, 474 pages'] as const;
/** What the method answered to the misspelled body. */
const RIGHT = recording.exchanges.find(({ name }) => name === 'misspelled')!.answer;
type Guess = (typeof GUESSES)[number];

/** What is different about each recorded body. */
const LABELS: Record<string, string> = {
  misspelled: '“title” misspelled',
  right: 'As it should be',
  extra: 'One field too many',
  quoted: 'The number in quotes',
  missing: 'No pages at all',
  cut: 'Cut off halfway',
  undeclared: 'Not declared as JSON',
};

@Component({
  selector: 'app-receive-json',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './receive-json.html',
  styleUrls: ['../../lesson/lesson.css', './receive-json.css'],
})
export class ReceiveJson {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly springBoot = recording.springBoot;
  protected readonly options = recording.exchanges.map(({ name }) => ({
    value: name,
    label: LABELS[name],
  }));
  protected readonly bookCode = recording.book;
  protected readonly controllerCode = recording.controller;
  protected readonly solutionPersonCode = recording.solutionPerson;
  protected readonly solutionCode = recording.solution;
  protected readonly solutionBody = recording.solutionBody;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly picked = signal(recording.exchanges[0].name);

  protected readonly sent = computed(() =>
    recording.exchanges.find(({ name }) => name === this.picked())!,
  );
  protected readonly response = computed(() => (this.answered() ? this.sent() : null));
  /** What the record's two parts held, as the method's answer tells it. */
  protected readonly fields = computed(() => {
    const response = this.response();
    const parts = /^Got (.*), (\d+) pages$/.exec(response?.answer ?? '');
    const nothing = response ? '–' : '?';
    return [
      { name: 'title', value: parts?.[1] ?? nothing },
      { name: 'pages', value: parts?.[2] ?? nothing },
    ];
  });

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.picked.set(recording.exchanges[0].name);
    this.progress.complete(this.slug());
  }
}
