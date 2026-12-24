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

const GUESSES = ['1', '0', 'No number: a mock cannot run'] as const;
/** What the mock answered to count() in the test that adds Emma, then counts. */
const RIGHT = recording.runs
  .find(({ test }) => test === 'counts')!
  .calls.find(({ asked }) => asked === 'count()')!.answered;
type Guess = (typeof GUESSES)[number];

type Version = 'counts' | 'asks' | 'told';

const VERSIONS: readonly SettingOption<Version>[] = [
  { value: 'counts', label: 'Adds Emma, then counts' },
  { value: 'asks', label: 'Checks that it asked to save' },
  { value: 'told', label: 'Tells the mock Emma is there' },
];

/** The line of each test that matters. */
const MARKS: Record<Version, string> = {
  counts: 'assertThat(service.count()).isEqualTo(1);',
  asks: 'verify(books).save(any(Book.class));',
  told: 'when(books.existsByTitle("Emma")).thenReturn(true);',
};

@Component({
  selector: 'app-test-with-a-fake',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting, TestRun],
  templateUrl: './test-with-a-fake.html',
  styleUrls: ['../../lesson/lesson.css', './test-with-a-fake.css'],
})
export class TestWithAFake {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly guesses = GUESSES;
  protected readonly right = RIGHT;
  protected readonly versions = VERSIONS;
  protected readonly marks = MARKS;
  protected readonly recording = recording;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly version = signal<Version>('counts');

  private readonly shown = computed(() =>
    recording.runs.find(({ test }) => test === this.version())!,
  );
  protected readonly calls = computed(() =>
    this.shown().calls.map(({ asked, answered }) => ({
      asked,
      answered: this.answered() ? answered : '?',
    })),
  );
  protected readonly results = computed(() => [this.shown().result]);
  protected readonly testClass = computed(() => recording[this.version()]);

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.version.set('counts');
    this.progress.complete(this.slug());
  }
}
