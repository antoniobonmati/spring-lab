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

type Database = 'h2' | 'postgres';
type Writing = 'catching' | 'onConflict';

const DATABASES: readonly SettingOption<Database>[] = [
  { value: 'h2', label: 'H2, in memory' },
  { value: 'postgres', label: 'PostgreSQL, in a container' },
];

const WRITINGS: readonly SettingOption<Writing>[] = [
  { value: 'catching', label: 'catches the duplicate' },
  { value: 'onConflict', label: 'says ON CONFLICT DO NOTHING' },
];

const RIGHT = 'The book after the second Dune is refused';
const GUESSES = ['It passes too', 'The catch misses: it fails at the second Dune', RIGHT] as const;
type Guess = (typeof GUESSES)[number];

/** What the page calls each answer of a database. */
const ANSWERS: Record<string, string> = {
  added: 'added',
  skipped: 'skipped',
  duplicate: 'error: duplicate',
  refused: 'refused',
  unreadable: 'cannot be read',
};

const EXPLANATIONS: Record<Writing, Record<Database, string>> = {
  catching: {
    postgres:
      'PostgreSQL gives up on the whole transaction at its first error: from then on it refuses every statement until the transaction ends. Catching the exception in Java does not change that. Nothing was imported.',
    h2: 'H2 refuses only the statement that failed and carries on, so the test passes. It says nothing about the database your application runs on.',
  },
  onConflict: {
    postgres:
      'With ON CONFLICT DO NOTHING there is no error: the second Dune is skipped and the transaction lives on. This is the fix.',
    h2: 'And the other way round: H2, as Spring Boot starts it, cannot read this PostgreSQL SQL. Code that works for real fails its test.',
  },
};

@Component({
  selector: 'app-a-real-database-in-a-test',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting, TestRun],
  templateUrl: './a-real-database-in-a-test.html',
  styleUrls: ['../../lesson/lesson.css', './a-real-database-in-a-test.css'],
})
export class ARealDatabaseInATest {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly databases = DATABASES;
  protected readonly writings = WRITINGS;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly database = signal<Database>('postgres');
  protected readonly writing = signal<Writing>('catching');

  private readonly shown = computed(
    () =>
      recording.runs[`${this.writing()}${this.database() === 'h2' ? 'H2' : 'Postgres'}` as const],
  );
  protected readonly inserts = computed(() =>
    recording.titles.map((title, index) => {
      const answer = this.answered() ? this.shown().answers[index] : undefined;
      const unsent = this.answered() ? 'not sent' : '?';
      return { title, answer, word: answer ? ANSWERS[answer] : unsent };
    }),
  );
  protected readonly after = computed(() =>
    this.answered() ? this.shown().rows.join(', ') || 'nothing' : '?',
  );
  protected readonly results = computed(() => [this.shown().result]);
  protected readonly importClass = computed(() => recording[this.writing()]);
  protected readonly testClass = computed(() => recording[`${this.database()}Test`]);
  protected readonly explanation = computed(() => EXPLANATIONS[this.writing()][this.database()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? 'Right: the book after the second Dune is refused.'
      : `You said “${this.answered()}”. The book after the second Dune is refused.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.database.set('postgres');
    this.writing.set('catching');
    this.progress.complete(this.slug());
  }
}
