import { Component, computed, inject, input, signal } from '@angular/core';
import { BuildIt } from '../../lesson/build-it';
import { CodeBehind } from '../../lesson/code-behind';
import { CodeSample } from '../../lesson/code-sample';
import { DeepDive } from '../../lesson/deep-dive';
import { Experiment } from '../../lesson/experiment';
import { Setting, SettingOption } from '../../lesson/setting';
import { Progress } from '../../progress';
import recording from './recording.json';

type Checks = keyof typeof recording.runs;
type Database = 'running' | 'stopped';

const CHECKS: readonly SettingOption<Checks>[] = [
  { value: 'usual', label: 'what Spring Boot checks by default' },
  { value: 'withDatabase', label: 'the database too' },
];

const DATABASES: readonly SettingOption<Database>[] = [
  { value: 'running', label: 'running' },
  { value: 'stopped', label: 'stopped' },
];

const GUESSES = [
  '200 UP',
  '503: the database is down',
  '404: you must switch it on first',
] as const;
/** What readiness answered by default, with the database stopped. */
const ASKED = recording.runs.usual.stopped.find(({ path }) => path.endsWith('/readiness'))!;
const RIGHT = `${ASKED.status} ${ASKED.health}`;
type Guess = (typeof GUESSES)[number];

const EXPLANATIONS: Record<Checks, Record<Database, string>> = {
  usual: {
    stopped:
      'Spring Boot keeps readiness and liveness to the application itself: neither looks at the database until you say so. Only /actuator/health noticed. A platform that asks readiness keeps sending customers to an application that cannot serve them.',
    running: 'With the database running, all three say UP, so nothing looks wrong.',
  },
  withDatabase: {
    stopped:
      'Readiness now includes the database, so the platform stops sending requests here until it is back. Liveness stays UP on purpose: restarting your application would not bring a database back.',
    running: 'With the database running, all three say UP.',
  },
};

@Component({
  selector: 'app-is-it-healthy',
  imports: [BuildIt, CodeBehind, CodeSample, DeepDive, Experiment, Setting],
  templateUrl: './is-it-healthy.html',
  styleUrls: ['../../lesson/lesson.css', './is-it-healthy.css'],
})
export class IsItHealthy {
  readonly slug = input.required<string>();

  private readonly progress = inject(Progress);

  protected readonly recording = recording;
  protected readonly checkOptions = CHECKS;
  protected readonly databases = DATABASES;
  protected readonly guesses = GUESSES;

  protected readonly guess = signal<Guess | null>(null);
  /** The guess the run answered; null before the first run. */
  protected readonly answered = signal<Guess | null>(null);
  protected readonly checks = signal<Checks>('usual');
  protected readonly database = signal<Database>('stopped');

  protected readonly probes = computed(() =>
    recording.runs[this.checks()][this.database()].map(({ path, status, health }) => ({
      path,
      status: this.answered() ? status : null,
      health: this.answered() ? health : '',
    })),
  );
  protected readonly explanation = computed(() => EXPLANATIONS[this.checks()][this.database()]);

  protected readonly verdict = computed(() =>
    this.answered() === RIGHT
      ? `Right: ${RIGHT}, by default.`
      : `You said “${this.answered()}”. By default it answers ${RIGHT}.`,
  );

  protected run(): void {
    const guess = this.guess();
    if (guess === null) return;
    this.answered.set(guess);
    this.checks.set('usual');
    this.database.set('stopped');
    this.progress.complete(this.slug());
  }
}
