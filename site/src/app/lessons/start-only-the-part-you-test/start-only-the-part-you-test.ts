import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { TestRun } from '../../lesson/test-run';
import { Progress } from '../../progress';
import recording from './recording.json';

type Start = keyof typeof recording.runs;

const STARTS: readonly SettingOption<Start>[] = [
  { value: 'whole', label: 'the whole application', note: '@SpringBootTest' },
  { value: 'slice', label: 'the web part', note: '@WebMvcTest' },
  { value: 'standIn', label: 'the web part, with a stand-in', note: '@MockitoBean' },
];

const RIGHT = 'It fails before the test runs';
const GUESSES = [
  'It passes: Spring starts the service too',
  'It passes: Spring puts in a fake service',
  RIGHT,
] as const;
type Guess = (typeof GUESSES)[number];

const EXPLANATIONS: Record<Start, string> = {
  whole:
    '@SpringBootTest starts everything, the database too, so the controller gets its real service. The test passes, and to check one address you started the whole application.',
  slice:
    '@WebMvcTest starts the web part only: your controller and what serves its requests. A @Service is not part of it, and Spring makes no fake on its own, so there is nothing to give the constructor. The application does not start.',
  standIn:
    '@MockitoBean puts a Mockito stand-in where BookService should be. The test tells it that book 99 is unknown, and your real @RestControllerAdvice turns that into 404. No repository and no database were started.',
};

const MARKS: Record<Start, string> = {
  whole: '@SpringBootTest',
  slice: '@WebMvcTest(BookController.class)',
  standIn: '@MockitoBean',
};

@Component({
  selector: 'app-start-only-the-part-you-test',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting, TestRun],
  templateUrl: './start-only-the-part-you-test.html',
  styleUrls: ['../../lesson/lesson.css', './start-only-the-part-you-test.css'],
})
export class StartOnlyThePartYouTest {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly starts = STARTS;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly start = signal<Start>('slice');

  private readonly shown = computed(() => recording.runs[this.start()]);
  protected readonly parts = computed(() =>
    this.shown().parts.map((part) => ({ ...part, state: this.answered() ? part.state : '?' })),
  );
  protected readonly results = computed(() => [this.shown().result]);
  protected readonly testClass = computed(() => recording[`${this.start()}Test`]);
  protected readonly mark = computed(() => MARKS[this.start()]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.start()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? 'Right: it fails before the test runs.'
      : `You said “${this.answered()}”. It fails before the test runs.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.start.set('slice');
    this.progress.complete(this.slug());
  }
}
